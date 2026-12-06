package org.example.citywatch.interface_adapter.saved_locations;

import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;
import org.example.citywatch.use_case.saved_locations.SavedLocationsInputBoundary;
import org.example.citywatch.use_case.saved_locations.SavedLocationsInputData;

public final class SavedLocationsController {
    private final SavedLocationsInputBoundary interactor;

    public SavedLocationsController(final SavedLocationsInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void load() {
        interactor.load();
    }

    public void add(final String label, final String address,
                    final String radiusMetres, final Match match) {
        interactor.add(new SavedLocationsInputData(label, address, radiusMetres,
                match));
    }

    public void edit(final String id, final String label, final String address,
                     final String radiusMetres, final Match match) {
        interactor.edit(id, new SavedLocationsInputData(
                label, address, radiusMetres, match));
    }

    public void delete(final String id) {
        interactor.delete(id);
    }
}
