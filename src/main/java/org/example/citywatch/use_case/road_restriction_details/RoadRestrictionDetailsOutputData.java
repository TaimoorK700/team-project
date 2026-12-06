package org.example.citywatch.use_case.road_restriction_details;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public final class RoadRestrictionDetailsOutputData {
    public final String sourceRecordId;
    public final String title;
    public final Optional<String> street;
    public final Optional<String> description;
    public final Optional<Instant> sourceUpdatedAt;
    public final List<Period> periods;
    public final String matchedLocationId;
    public final String matchedLocationLabel;
    public final double distanceMetres;
    public final boolean listed;
    public final boolean bookmarked;

    RoadRestrictionDetailsOutputData(
            String sourceRecordId, String title, Optional<String> street,
            Optional<String> description, Optional<Instant> sourceUpdatedAt,
            List<Period> periods, String matchedLocationId,
            String matchedLocationLabel, double distanceMetres,
            boolean listed, boolean bookmarked) {
        this.sourceRecordId = sourceRecordId;
        this.title = title;
        this.street = street;
        this.description = description;
        this.sourceUpdatedAt = sourceUpdatedAt;
        this.periods = List.copyOf(periods);
        this.matchedLocationId = matchedLocationId;
        this.matchedLocationLabel = matchedLocationLabel;
        this.distanceMetres = distanceMetres;
        this.listed = listed;
        this.bookmarked = bookmarked;
    }

    public static final class Period {
        public final Optional<Instant> start;
        public final Optional<Instant> end;

        Period(Optional<Instant> start, Optional<Instant> end) {
            this.start = start;
            this.end = end;
        }
    }
}
