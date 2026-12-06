package org.example.citywatch.use_case.road_dashboard;

import java.util.Optional;

public class RoadDashboardInputData {
    public final Optional<String> selectedLocationId;
    public final Optional<String> selectedCategory;

    public RoadDashboardInputData(Optional<String> selectedLocationId,
                                  Optional<String> selectedCategory) {
        this.selectedLocationId = selectedLocationId;
        this.selectedCategory = selectedCategory;
    }
}
