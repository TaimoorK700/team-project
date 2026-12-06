package org.example.citywatch.use_case.gateway;

import org.example.citywatch.entity.Checks;
import org.example.citywatch.entity.IncidentSource;

import java.util.Objects;
import java.util.Optional;

/**
 * Only COMPLETE results may replace a cached snapshot or trigger change
 * detection.
 */
public final class IncidentFetchResult {
    public enum Outcome { COMPLETE, INCOMPLETE, FAILED }

    private final IncidentSource source;
    private final Outcome outcome;
    private final Optional<IncidentSnapshot> snapshot;
    private final Optional<String> message;

    private IncidentFetchResult(final IncidentSource source, final Outcome outcome,
                                final Optional<IncidentSnapshot> snapshot,
                                final Optional<String> message) {
        this.source = Objects.requireNonNull(source);
        this.outcome = outcome;
        this.snapshot = snapshot;
        this.message = message;
    }

    public static IncidentFetchResult complete(final IncidentSnapshot snapshot) {
        return new IncidentFetchResult(snapshot.getSource(), Outcome.COMPLETE,
                Optional.of(snapshot), Optional.empty());
    }

    public static IncidentFetchResult incomplete(final IncidentSource source,
                                                 final String reason) {
        return new IncidentFetchResult(source, Outcome.INCOMPLETE,
                Optional.empty(), Optional.of(Checks.text(reason)));
    }

    public static IncidentFetchResult failed(final IncidentSource source,
                                             final String reason) {
        return new IncidentFetchResult(source, Outcome.FAILED,
                Optional.empty(), Optional.of(Checks.text(reason)));
    }

    public IncidentSource getSource() {
        return source;
    }

    public Outcome getOutcome() {
        return outcome;
    }

    public Optional<IncidentSnapshot> getSnapshot() {
        return snapshot;
    }

    public Optional<String> getMessage() {
        return message;
    }
}
