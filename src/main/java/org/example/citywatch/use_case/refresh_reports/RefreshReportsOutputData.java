package org.example.citywatch.use_case.refresh_reports;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public final class RefreshReportsOutputData {
    public enum Outcome { REFRESHED, INCOMPLETE, FAILED }

    public final List<SourceResult> results;

    public RefreshReportsOutputData(final List<SourceResult> results) {
        this.results = List.copyOf(results);
    }

    public static final class SourceResult {
        public final String source;
        public final Outcome outcome;
        //why the source was not refreshed; empty when REFRESHED
        public final Optional<String> message;
        //latest successful retrieval time, new or retained; empty if never
        // retrieved
        public final Optional<Instant> lastSuccessfulRetrieval;
        //updates committed this refresh; 0 for baseline or skipped source
        public final int updatesRecorded;

        public SourceResult(final String source, final Outcome outcome,
                            final Optional<String> message,
                            final Optional<Instant> lastSuccessfulRetrieval,
                            final int updatesRecorded) {
            if (updatesRecorded < 0) {
                throw new IllegalArgumentException(
                        "updatesRecorded cannot be negative");
            }
            this.source = Objects.requireNonNull(source);
            this.outcome = Objects.requireNonNull(outcome);
            this.message = Objects.requireNonNull(message);
            this.lastSuccessfulRetrieval =
                    Objects.requireNonNull(lastSuccessfulRetrieval);
            this.updatesRecorded = updatesRecorded;
        }
    }
}
