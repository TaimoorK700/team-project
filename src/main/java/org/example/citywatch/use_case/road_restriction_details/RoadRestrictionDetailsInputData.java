package org.example.citywatch.use_case.road_restriction_details;

import java.util.Objects;

public final class RoadRestrictionDetailsInputData {
    public final String sourceRecordId;
    public final String matchedLocationId;
    public final String matchedLocationLabel;
    public final double distanceMetres;

    public RoadRestrictionDetailsInputData(
            String sourceRecordId, String matchedLocationId,
            String matchedLocationLabel, double distanceMetres) {
        this.sourceRecordId = Objects.requireNonNull(sourceRecordId);
        this.matchedLocationId = Objects.requireNonNull(matchedLocationId);
        this.matchedLocationLabel = Objects.requireNonNull(matchedLocationLabel);

        if (!Double.isFinite(distanceMetres) || distanceMetres < 0) {
            throw new IllegalArgumentException(
                    "Distance must be finite and non-negative.");
        }
        this.distanceMetres = distanceMetres;
    }
}
