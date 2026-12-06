package org.example.citywatch.use_case.refresh_reports;

import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.IncidentUpdate;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.IncidentFeed;
import org.example.citywatch.use_case.gateway.IncidentFetchResult;
import org.example.citywatch.use_case.gateway.IncidentSnapshot;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputData.Outcome;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputData.SourceResult;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class RefreshReportsInteractor
        implements RefreshReportsInputBoundary {
    private static final Logger LOGGER =
            Logger.getLogger(RefreshReportsInteractor.class.getName());

    private final List<IncidentFeed> feeds;
    private final IncidentCache cache;
    private final Executor fetchExecutor;
    private final ReportChangeDetector detector;
    private final RefreshReportsOutputBoundary output;

    /**
     * Fetches sources one at a time on the calling thread.
     */
    public RefreshReportsInteractor(final List<IncidentFeed> feeds,
                                    final IncidentCache cache,
                                    final ReportChangeDetector detector,
                                    final RefreshReportsOutputBoundary output) {
        this(feeds, cache, detector, output, Runnable::run);
    }

    /**
     * @param fetchExecutor runs the network fetches; a pool with one thread
     *                      per source
     *                      fetches all sources at the same time
     */
    public RefreshReportsInteractor(final List<IncidentFeed> feeds,
                                    final IncidentCache cache,
                                    final ReportChangeDetector detector,
                                    final RefreshReportsOutputBoundary output,
                                    final Executor fetchExecutor) {
        this.feeds = List.copyOf(feeds);
        this.cache = Objects.requireNonNull(cache);
        this.detector = Objects.requireNonNull(detector);
        this.output = Objects.requireNonNull(output);
        this.fetchExecutor = Objects.requireNonNull(fetchExecutor);

        if (this.feeds.isEmpty()) {
            throw new IllegalArgumentException(
                    "At least one source must be configured");
        }
        Set<IncidentSource> seen = EnumSet.noneOf(IncidentSource.class);
        for (IncidentFeed feed : this.feeds) {
            if (!seen.add(feed.getSource())) {
                throw new IllegalArgumentException(
                        "Two feeds share source " + feed.getSource());
            }
        }
    }

    /**
     * Starts every source's fetch at once, then detects and commits one
     * source at a time
     * in feed order, and presents one result per source.
     * Synchronized so two refreshes never commit at the same time.
     */
    @Override
    public synchronized void refresh() {
        //phase 1: start all network fetches without waiting for any of them
        List<CompletableFuture<IncidentFetchResult>> pending =
                new ArrayList<>();
        for (IncidentFeed feed : feeds) {
            pending.add(fetchInBackground(feed));
        }

        //phase 2: wait for each result in order, then detect and commit
        // sequentially
        List<SourceResult> results = new ArrayList<>();
        for (int i = 0; i < feeds.size(); i++) {
            IncidentFetchResult fetched = pending.get(i).join();
            results.add(processResult(feeds.get(i).getSource(), fetched));
        }
        output.presentRefresh(new RefreshReportsOutputData(results));
    }

    //HELPERS

    /**
     * Starts one fetch on the fetch executor. An unexpected exception from
     * the adapter
     * becomes a FAILED result, so one broken source cannot stop the others.
     */
    private CompletableFuture<IncidentFetchResult> fetchInBackground(
            final IncidentFeed feed) {
        IncidentSource source = feed.getSource();
        try {
            return CompletableFuture.supplyAsync(() -> {
                try {
                    return feed.fetch();
                } catch (RuntimeException e) {
                    LOGGER.log(Level.WARNING,
                            "Unexpected error fetching " + source, e);
                    return IncidentFetchResult.failed(source,
                            "Unexpected error while refreshing");
                }
            }, fetchExecutor);
        } catch (RuntimeException e) {
            //the executor refused the task (for example, it was shut down)
            LOGGER.log(Level.WARNING, "Could not start fetch for " + source, e);
            return CompletableFuture.completedFuture(
                    IncidentFetchResult.failed(source,
                            "Unexpected error while refreshing"));
        }
    }

    /**
     * Handles one source's fetched result: only a complete response is
     * compared and committed.
     * Every failure becomes a FAILED or INCOMPLETE result for this source only.
     */
    private SourceResult processResult(final IncidentSource source,
                                       final IncidentFetchResult fetched) {
        try {
            if (fetched.getSource() != source) {
                throw new IllegalStateException("Feed for " + source +
                        " returned a result for " + fetched.getSource());
            }

            if (fetched.getOutcome() != IncidentFetchResult.Outcome.COMPLETE) {
                Outcome outcome = fetched.getOutcome()
                        == IncidentFetchResult.Outcome.INCOMPLETE
                        ? Outcome.INCOMPLETE : Outcome.FAILED;
                return skipped(source, outcome,
                        fetched.getMessage().orElse("No details given"));
            }

            IncidentSnapshot current = fetched.getSnapshot().orElseThrow();
            Optional<IncidentSnapshot> previous =
                    cache.getLatestSnapshot(source);

            List<IncidentUpdate> updates =
                    markRelisted(detector.detect(previous, current));
            cache.commit(current, updates);

            return new SourceResult(source.name(), Outcome.REFRESHED,
                    Optional.empty(), Optional.of(current.getRetrievedAt()),
                    updates.size());
        } catch (DataAccessException e) {
            return skipped(source, Outcome.FAILED,
                    "Could not save reports: " + e.getMessage());
        } catch (RuntimeException e) {
            LOGGER.log(Level.WARNING, "Unexpected error refreshing " + source,
                    e);
            return skipped(source, Outcome.FAILED,
                    "Unexpected error while refreshing");
        }
    }

    /**
     * The detector only compares against the previous snapshot, so a report
     * that disappeared
     * and came back looks NEWLY_OBSERVED. If the cache already knows the
     * report, it's RELISTED.
     */
    private List<IncidentUpdate> markRelisted(final List<IncidentUpdate> updates)
            throws DataAccessException {
        List<IncidentUpdate> result = new ArrayList<>(updates.size());
        for (IncidentUpdate update : updates) {
            if (update.getKind() == IncidentUpdate.Kind.NEWLY_OBSERVED
                    && cache.find(update.getIncidentKey()).isPresent()) {
                update = new IncidentUpdate(update.getId(),
                        update.getIncidentKey(),
                        update.getObservedAt(), IncidentUpdate.Kind.RELISTED,
                        update.getChangedFields());
            }
            result.add(update);
        }
        return result;
    }

    /**
     * Builds a result for a source that was not refreshed,
     * carrying the retained retrieval time so the UI can show how old its
     * data is.
     */
    private SourceResult skipped(final IncidentSource source, final Outcome outcome,
                                 final String message) {
        Optional<java.time.Instant> retained;
        try {
            retained = cache.getLatestSnapshot(source)
                    .map(IncidentSnapshot::getRetrievedAt);
        } catch (DataAccessException e) {
            retained = Optional.empty();
        }
        return new SourceResult(source.name(), outcome, Optional.of(message),
                retained, 0);
    }

}
