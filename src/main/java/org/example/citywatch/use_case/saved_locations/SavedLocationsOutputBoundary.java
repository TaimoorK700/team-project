package org.example.citywatch.use_case.saved_locations;

import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;

import java.util.List;

public interface SavedLocationsOutputBoundary {
    void presentLocations(SavedLocationsOutputData output);

    void presentError(String message);

    void presentAddressChoices(List<Match> choices);
}
