package org.example.citywatch.use_case.road_restriction_details;

import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.SavedLocation;

public final class RoadRestrictionDetailsOutputData {
    public final Incident report;
    public final SavedLocation matchedLocation;
    public final double distanceMetres;
    public final boolean listed;
    public final boolean bookmarked;

    RoadRestrictionDetailsOutputData(Incident report,
                                     RoadRestrictionDetailsInputData input,
                                     boolean listed, boolean bookmarked) {
        this.report = report;
        this.matchedLocation = input.matchedLocation;
        this.distanceMetres = input.distanceMetres;
        this.listed = listed;
        this.bookmarked = bookmarked;
    }
}
