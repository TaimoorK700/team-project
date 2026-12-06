package org.example.citywatch.use_case.incident_preferences;

import org.example.citywatch.entity.RankingWeights;
import org.example.citywatch.entity.UserPreferences;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.ProfileRepository;

import java.util.Objects;
import java.util.Set;

public final class IncidentPreferencesInteractor
        implements IncidentPreferencesInputBoundary {
    private final ProfileRepository repository;
    private final IncidentPreferencesOutputBoundary output;

    public IncidentPreferencesInteractor(
            final ProfileRepository repository,
            final IncidentPreferencesOutputBoundary output) {
        this.repository = Objects.requireNonNull(repository);
        this.output = Objects.requireNonNull(output);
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

        presentPreferences(profile.getPreferences(), false);
    }

    @Override
    public void save(final IncidentPreferencesInputData input) {
        UserProfile updated;

        try {
            UserPreferences preferences = createPreferences(input);

            // Reload before saving so we preserve the latest profile sections.
            UserProfile current = loadProfile();
            updated = current.withPreferences(preferences);
            repository.save(updated);
        } catch (IllegalArgumentException | DataAccessException exception) {
            output.presentError(exception.getMessage());
            return;
        }

        // Report success only after persistence succeeds.
        presentPreferences(updated.getPreferences(), true);
    }

    @Override
    public void previewDefaults() {
        presentPreferences(UserPreferences.defaults(), false);
    }

    private void presentPreferences(final UserPreferences preferences,
                                    final boolean saved) {
        RankingWeights weights = preferences.getRankingWeights();
        output.presentPreferences(new IncidentPreferencesOutputData(
                preferences.getCategories(),
                preferences.getMaximumAge(),
                preferences.getIncludeUnknownTimes(),
                weights.getProximity(),
                weights.getRecency(),
                weights.getCategory(),
                weights.getSeverity(),
                saved));
    }

    private UserProfile loadProfile() throws DataAccessException {
        return repository.load()
                .orElseGet(() -> UserProfile.empty("local"));
    }

    private static UserPreferences createPreferences(
            final IncidentPreferencesInputData input) {
        if (input == null) {
            throw new IllegalArgumentException(
                    "Enter the incident preferences.");
        }
        if (input.maximumAge == null) {
            throw new IllegalArgumentException(
                    "Choose a recency setting.");
        }

        if (input.specificCategories == null) {
            throw new IllegalArgumentException(
                    "Choose a restriction type option.");
        }

        Set<String> categories = input.specificCategories.orElseGet(Set::of);
        if (input.specificCategories.isPresent() && categories.isEmpty()) {
            throw new IllegalArgumentException(
                    "Select at least one restriction type or choose All "
                            + "restriction types.");
        }

        double proximity = parseWeight(
                input.proximityWeight, "Proximity weight");
        double recency = parseWeight(
                input.recencyWeight, "Recency weight");
        double category = parseWeight(
                input.categoryWeight, "Category weight");
        double severity = parseWeight(
                input.severityWeight, "Severity weight");

        double total = proximity + recency + category + severity;

        if (!Double.isFinite(total) || total <= 0) {
            throw new IllegalArgumentException(
                    "At least one ranking weight must be greater than zero, "
                            + "and the total must be finite.");
        }

        return new UserPreferences(
                categories,
                input.maximumAge,
                input.includeUnknownTimes,
                new RankingWeights(
                        proximity, recency, category, severity));
    }


    private static double parseWeight(final String text, final String field) {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException(field + " is required.");
        }

        double value;

        try {
            value = Double.parseDouble(text.strip());
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(
                    field + " must be a number.");
        }

        if (!Double.isFinite(value) || value < 0) {
            throw new IllegalArgumentException(
                    field + " must be finite and zero or greater.");
        }

        return value;
    }
}
