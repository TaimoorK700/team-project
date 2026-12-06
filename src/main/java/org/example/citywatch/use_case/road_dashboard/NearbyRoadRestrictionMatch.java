package org.example.citywatch.use_case.road_dashboard;

import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.SavedLocation;


public final class NearbyRoadRestrictionMatch {
    private final Incident incident;
    private final SavedLocation matchedLocation;
    private final double distanceMeters;


    public NearbyRoadRestrictionMatch(final Incident incident,
                                      final SavedLocation matchedLocation,
                                      final double distanceMeters) {
        this.incident = incident;
        this.matchedLocation = matchedLocation;
        this.distanceMeters = distanceMeters;
    }

    public Incident getIncident() {
        return incident;
    }

    public SavedLocation getMatchedLocation() {
        return matchedLocation;
    }

    public double getDistanceMetres() {
        return distanceMeters;
    }
}
