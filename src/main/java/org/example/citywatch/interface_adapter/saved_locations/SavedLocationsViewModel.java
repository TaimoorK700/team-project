package org.example.citywatch.interface_adapter.saved_locations;

import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;
import org.example.citywatch.use_case.saved_locations.SavedLocationsOutputData.LocationData;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

public final class SavedLocationsViewModel {
    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private List<LocationData> locations = List.of();
    private List<Match> addressChoices = List.of();
    private String error = "";

    public List<LocationData> getLocations() {
        return locations;
    }

    public String getError() {
        return error;
    }

    public List<Match> takeAddressChoices() {
        List<Match> choices = addressChoices;
        addressChoices = List.of();
        return choices;
    }

    public void showAddressChoices(final List<Match> choices) {
        addressChoices = List.copyOf(choices);
        error = "";
        changes.firePropertyChange("error", null, error);
    }

    public void showLocations(final List<LocationData> locations) {
        this.locations = List.copyOf(locations);
        error = "";
        changes.firePropertyChange("locations", null, this.locations);
    }

    public void showError(final String message) {
        error = message;
        changes.firePropertyChange("error", null, message);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }
}
