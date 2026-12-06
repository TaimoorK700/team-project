package org.example.citywatch.use_case.ttc_disruptions;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Result of loading TTC disruptions.
 */
public final class TtcDisruptionsOutputData {

    public final Optional<Instant> retrievedAt;
            // when the alerts were fetched
    public final boolean hasSubscriptions;
    public final List<AlertRow> matches;
    public final List<AlertRow> generalAdvisories;

    /**
     * @param retrievedAt      when the TTC snapshot was fetched, or empty if
     *                        there is none
     * @param hasSubscriptions whether the user follows any route or station
     * @param result           the matcher result
     */
    public TtcDisruptionsOutputData(final Optional<Instant> retrievedAt,
                                    final boolean hasSubscriptions,
                                    final List<AlertRow> matches,
                                    final List<AlertRow> generalAdvisories) {
        this.retrievedAt = retrievedAt;
        this.hasSubscriptions = hasSubscriptions;
        this.matches = List.copyOf(matches);
        this.generalAdvisories = List.copyOf(generalAdvisories);
    }

    /**
     * An alert as simple values.
     */
    public static final class AlertRow {
        public final String alertId;
        public final String title;
        public final Optional<String> description;
        public final List<String> affectedNames;
                // Display names of the affected subscriptions
        public final List<PeriodRow> periods;
        public final Optional<String> sourceUrl;

        public AlertRow(final String alertId, final String title,
                        final Optional<String> description,
                        final List<String> affectedNames, final List<PeriodRow> periods,
                        final Optional<String> sourceUrl) {
            this.alertId = alertId;
            this.title = title;
            this.description = description;
            this.sourceUrl = sourceUrl;
            this.affectedNames = affectedNames;
            this.periods = periods;
        }
    }

    /**
     * One affective period of an alert.
     */
    public static final class PeriodRow {
        public final Optional<Instant> start;
        public final Optional<Instant> end;

        public PeriodRow(final Optional<Instant> start, final Optional<Instant> end) {
            this.start = start;
            this.end = end;
        }
    }
}
