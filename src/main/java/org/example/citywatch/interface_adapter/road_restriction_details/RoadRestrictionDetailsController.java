package org.example.citywatch.interface_adapter.road_restriction_details;

import java.util.function.Consumer;

import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsInputBoundary;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsInputData;

public final class RoadRestrictionDetailsController {
    private final RoadRestrictionDetailsInputBoundary interactor;
    private final Consumer<String> addRoadBookmark;

    public RoadRestrictionDetailsController(
            RoadRestrictionDetailsInputBoundary interactor,
            Consumer<String> addRoadBookmark) {
        this.interactor = interactor;
        this.addRoadBookmark = addRoadBookmark;
    }

    public void open(String sourceRecordId, String matchedLocationId,
                     String matchedLocationLabel, double distanceMetres) {
        interactor.open(new RoadRestrictionDetailsInputData(
                sourceRecordId, matchedLocationId, matchedLocationLabel, distanceMetres));
    }

    public void bookmark(String sourceRecordId, String matchedLocationId,
                         String matchedLocationLabel, double distanceMetres) {
        addRoadBookmark.accept(sourceRecordId);
        open(sourceRecordId, matchedLocationId, matchedLocationLabel, distanceMetres);
    }
}