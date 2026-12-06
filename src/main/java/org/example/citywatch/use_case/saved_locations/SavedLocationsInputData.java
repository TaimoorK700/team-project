package org.example.citywatch.use_case.saved_locations;

import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;

public final class SavedLocationsInputData {
    public final String label;
    public final String address;
    public final String radiusMetres;
    public final Match selectedMatch;

    public SavedLocationsInputData(final String label, final String address,
                                   final String radiusMetres, final Match selectedMatch) {
        this.label = label;
        this.address = address;
        this.radiusMetres = radiusMetres;
        this.selectedMatch = selectedMatch;
    }
}
