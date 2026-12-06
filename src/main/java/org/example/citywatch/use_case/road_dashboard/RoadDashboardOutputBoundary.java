package org.example.citywatch.use_case.road_dashboard;

public interface RoadDashboardOutputBoundary {
    void present(RoadDashboardOutputData data);

    void presentError(String message);
}
