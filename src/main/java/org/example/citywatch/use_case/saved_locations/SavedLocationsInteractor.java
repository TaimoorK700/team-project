package org.example.citywatch.use_case.saved_locations;

import org.example.citywatch.entity.SavedLocation;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.AddressGeocoder;
import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.ProfileRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

public final class SavedLocationsInteractor
        implements SavedLocationsInputBoundary {
    private final ProfileRepository repository;
    private final AddressGeocoder geocoder;
    private final SavedLocationsOutputBoundary output;

    public SavedLocationsInteractor(final ProfileRepository repository,
                                    final AddressGeocoder geocoder,
                                    final SavedLocationsOutputBoundary output) {
        this.repository = repository;
        this.geocoder = geocoder;
        this.output = output;
    }

    @Override
    public void load() {
        UserProfile profile;

        try {
            profile = loadProfile();
        } catch (DataAccessException exception) {
            output.presentError(exception.getMessage());
            return;
        }

        presentLocations(profile.getSavedLocations());
    }

    @Override
    public void add(final SavedLocationsInputData input) {
        saveLocation(null, input, false);
    }

    @Override
    public void edit(final String locationId, final SavedLocationsInputData input) {
        saveLocation(locationId, input, true);
    }

    @Override
    public void delete(final String locationId) {
        update(locations ->
                locations.remove(findIndex(locations, locationId)));
    }

    private UserProfile loadProfile() throws DataAccessException {
        return repository.load()
                .orElseGet(() -> UserProfile.empty("local"));
    }

    private void update(final Consumer<List<SavedLocation>> change) {
        UserProfile updatedProfile;

        try {
            UserProfile currentProfile = loadProfile();

            List<SavedLocation> updatedLocations =
                    new ArrayList<>(currentProfile.getSavedLocations());

            change.accept(updatedLocations);

            // Preserve preferences, subscriptions, bookmarks, and profile ID.
            updatedProfile =
                    currentProfile.withSavedLocations(updatedLocations);

            repository.save(updatedProfile);
        } catch (IllegalArgumentException | DataAccessException exception) {
            output.presentError(exception.getMessage());
            return;
        }

        // Update the screen only after saving succeeds.
        presentLocations(updatedProfile.getSavedLocations());
    }

    private void presentLocations(final List<SavedLocation> savedLocations) {
        List<SavedLocationsOutputData.LocationData> rows =
                new ArrayList<>(savedLocations.size());
        for (SavedLocation location : savedLocations) {
            rows.add(new SavedLocationsOutputData.LocationData(
                    location.getId(),
                    location.getLabel(),
                    location.getAddress(),
                    location.getRadiusMetres()));
        }
        output.presentLocations(new SavedLocationsOutputData(rows));
    }

    private void saveLocation(final String locationId, final SavedLocationsInputData input,
                              final boolean editing) {
        try {
            SavedLocation previous = null;
            if (editing) {
                List<SavedLocation> locations =
                        loadProfile().getSavedLocations();
                previous = locations.get(findIndex(locations, locationId));
            }

            SavedLocation saved = resolveLocation(previous, input);
            if (saved == null) {
                return;
            }

            update(locations -> {
                if (editing) {
                    locations.set(findIndex(locations, locationId), saved);
                } else {
                    locations.add(saved);
                }
            });
        } catch (IllegalArgumentException | DataAccessException exception) {
            output.presentError(exception.getMessage());
        }
    }

    private SavedLocation resolveLocation(final SavedLocation previous,
                                          final SavedLocationsInputData input)
            throws DataAccessException {
        if (input == null) {
            throw new IllegalArgumentException("Enter the location details.");
        }
        if (input.label == null || input.label.isBlank()) {
            throw new IllegalArgumentException("Enter a location label.");
        }

        String label = input.label.strip();
        double radius = parseNumber(input.radiusMetres, "Radius");
        if (radius <= 0) {
            throw new IllegalArgumentException(
                    "Radius must be finite and positive.");
        }

        String address = input.address == null ? "" : input.address.strip();
        if (previous != null && address.equalsIgnoreCase(
                previous.getAddress())) {
            return new SavedLocation(previous.getId(), label,
                    previous.getAddress(),
                    previous.getCoordinates(), radius);
        }
        if (address.isEmpty()) {
            throw new IllegalArgumentException(
                    "Enter a Toronto street address.");
        }

        Match match = input.selectedMatch;
        if (match == null) {
            List<Match> choices = geocoder.lookup(address);
            if (choices.isEmpty()) {
                throw new IllegalArgumentException(
                        "No matching Toronto address found. Check the address"
                                + " and try again.");
            }

            List<Match> exact = new ArrayList<>();
            for (Match choice : choices) {
                if (choice.exact) {
                    exact.add(choice);
                }
            }

            if (exact.size() != 1) {
                output.presentAddressChoices(exact.isEmpty() ? choices : exact);
                return null;
            }
            match = exact.get(0);
        }

        String id = previous == null ? UUID.randomUUID().toString() :
                previous.getId();
        return new SavedLocation(id, label, match.address, match.coordinates,
                radius);
    }

    private static double parseNumber(final String value, final String field) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }

        double number;
        try {
            number = Double.parseDouble(value.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    field + " must be a number, for example 43.66.");
        }

        if (!Double.isFinite(number)) {
            throw new IllegalArgumentException(
                    field + " must be a finite number.");
        }

        return number;
    }

    private static int findIndex(final List<SavedLocation> locations, final String id) {
        for (int i = 0; i < locations.size(); i++) {
            if (locations.get(i).getId().equals(id)) {
                return i;
            }
        }

        throw new IllegalArgumentException(
                "That location no longer exists. Reload and select a location"
                        + ".");
    }
}
