package org.example.citywatch.use_case.road_restriction_details;

public interface RoadRestrictionDetailsOutputBoundary {
    void presentDetails(RoadRestrictionDetailsOutputData data);

    void presentError(String message);
}
