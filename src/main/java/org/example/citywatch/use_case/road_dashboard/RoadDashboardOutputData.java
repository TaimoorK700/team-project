package org.example.citywatch.use_case.road_dashboard;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class RoadDashboardOutputData {
    // Each state gets its own message in the presenter.
    public enum State {
        NO_SAVED_LOCATIONS, REPORTS_NOT_LOADED, NO_MATCHES, RESULTS
    }

    public static final class LocationOption {
        public final String id;
        public final String label;

        LocationOption(String id, String label) {
            this.id = id;
            this.label = label;
        }
    }

    public static final class RankedRow {
        public final String sourceRecordId;
        public final String title;
        public final Optional<String> street;
        public final String matchedLocationLabel;
        public final double distanceMetres;
        public final Optional<Instant> sourceUpdatedAt;
        public final Optional<Instant> reportedAt;
        public final List<Period> periods;

        RankedRow(String sourceRecordId, String title, Optional<String> street,
                  String matchedLocationLabel, double distanceMetres,
                  Optional<Instant> sourceUpdatedAt,
                  Optional<Instant> reportedAt,
                  List<Period> periods) {
            this.sourceRecordId = sourceRecordId;
            this.title = title;
            this.street = street;
            this.matchedLocationLabel = matchedLocationLabel;
            this.distanceMetres = distanceMetres;
            this.sourceUpdatedAt = sourceUpdatedAt;
            this.reportedAt = reportedAt;
            this.periods = List.copyOf(periods);
        }
    }

    public static final class Period {
        public final Optional<Instant> start;
        public final Optional<Instant> end;

        Period(Optional<Instant> start, Optional<Instant> end) {
            this.start = start;
            this.end = end;
        }
    }

    public final State state;
    public final Optional<String> selectedLocationId;
    public final Optional<String> selectedCategory;
    public final List<LocationOption> locations;
    public final List<String> categories;
    public final List<RankedRow> ranked;
    public final Optional<Instant> lastRetrievedAt;

    RoadDashboardOutputData(State state, Optional<String> selectedLocationId,
                            Optional<String> selectedCategory,
                            List<LocationOption> locations,
                            List<String> categories, List<RankedRow> ranked,
                            Optional<Instant> lastRetrievedAt) {
        this.state = state;
        this.selectedLocationId = selectedLocationId;
        this.selectedCategory = selectedCategory;
        this.locations = List.copyOf(locations);
        this.categories = List.copyOf(categories);
        this.ranked = List.copyOf(ranked);
        this.lastRetrievedAt = lastRetrievedAt;
    }
}
