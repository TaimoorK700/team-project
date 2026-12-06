package org.example.citywatch.interface_adapter.road_dashboard;

import org.example.citywatch.use_case.road_dashboard.RoadDashboardInputBoundary;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardInputData;

import java.util.Optional;

public final class RoadDashboardController {
    private final RoadDashboardInputBoundary interactor;

    public RoadDashboardController(RoadDashboardInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void load(Optional<String> locationId, Optional<String> category) {
        // Bridge between Swing and the use case.
        interactor.load(new RoadDashboardInputData(locationId, category));
    }
}
