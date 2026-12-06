package org.example.citywatch.interface_adapter.incident_preferences;

import org.example.citywatch.use_case.incident_preferences.IncidentPreferencesInputBoundary;
import org.example.citywatch.use_case.incident_preferences.IncidentPreferencesInputData;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

public final class IncidentPreferencesController {
    private final IncidentPreferencesInputBoundary interactor;

    public IncidentPreferencesController(
            final IncidentPreferencesInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void load() {
        interactor.load();
    }

    public void previewDefaults() {
        interactor.previewDefaults();
    }

    public void save(
            final Optional<Set<String>> specificCategories,
            final Optional<Duration> maximumAge,
            final boolean includeUnknownTimes,
            final String proximityWeight,
            final String recencyWeight,
            final String categoryWeight,
            final String severityWeight) {
        interactor.save(new IncidentPreferencesInputData(
                specificCategories,
                maximumAge,
                includeUnknownTimes,
                proximityWeight,
                recencyWeight,
                categoryWeight,
                severityWeight));
    }
}
