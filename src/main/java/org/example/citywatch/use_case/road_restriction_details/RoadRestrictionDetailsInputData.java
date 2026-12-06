package org.example.citywatch.use_case.road_restriction_details;

import org.example.citywatch.entity.IncidentKey;
import org.example.citywatch.entity.SavedLocation;

import java.util.Objects;

public final class RoadRestrictionDetailsInputData {
    public final IncidentKey key;
    public final SavedLocation matchedLocation;
    public final double distanceMetres;

    public RoadRestrictionDetailsInputData(final IncidentKey key,
                                           final SavedLocation matchedLocation,
                                           final double distanceMetres) {
        this.key = Objects.requireNonNull(key);
        this.matchedLocation = Objects.requireNonNull(matchedLocation);

        if (!Double.isFinite(distanceMetres) || distanceMetres < 0) {
            throw new IllegalArgumentException(
                    "Distance must be finite and non-negative.");
        }
        this.distanceMetres = distanceMetres;
    }
}
