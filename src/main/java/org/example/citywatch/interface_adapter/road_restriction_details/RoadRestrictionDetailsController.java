package org.example.citywatch.interface_adapter.road_restriction_details;

import org.example.citywatch.entity.IncidentKey;
import org.example.citywatch.interface_adapter.bookmarks.BookmarksController;
import org.example.citywatch.use_case.road_dashboard.NearbyRoadRestrictionMatch;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsInputBoundary;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsInputData;

public final class RoadRestrictionDetailsController {
    private final RoadRestrictionDetailsInputBoundary interactor;
    private final BookmarksController bookmarks;

    public RoadRestrictionDetailsController(
            final RoadRestrictionDetailsInputBoundary interactor,
            final BookmarksController bookmarks) {
        this.interactor = interactor;
        this.bookmarks = bookmarks;
    }

    public void open(final NearbyRoadRestrictionMatch match) {
        // Keep the dashboard's original key, location, and distance together.
        interactor.open(new RoadRestrictionDetailsInputData(
                match.getIncident().getKey(), match.getMatchedLocation(),
                match.getDistanceMetres()));
    }

    public void bookmark(final NearbyRoadRestrictionMatch match) {
        // The shared bookmark flow saves the report and updates the
        // Bookmarks tab.
        IncidentKey key = match.getIncident().getKey();
        bookmarks.add(key.getSource().name(), key.getSourceRecordId());

        // Read the profile again so the button reflects what was actually
        // saved.
        open(match);
    }
}
