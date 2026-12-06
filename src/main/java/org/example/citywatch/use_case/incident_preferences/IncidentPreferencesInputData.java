package org.example.citywatch.use_case.incident_preferences;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

public final class IncidentPreferencesInputData {
    public final Optional<Set<String>> specificCategories;
    public final Optional<Duration> maximumAge;
    public final boolean includeUnknownTimes;
    public final String proximityWeight;
    public final String recencyWeight;
    public final String categoryWeight;
    public final String severityWeight;

    public IncidentPreferencesInputData(
            final Optional<Set<String>> specificCategories,
            final Optional<Duration> maximumAge,
            final boolean includeUnknownTimes,
            final String proximityWeight,
            final String recencyWeight,
            final String categoryWeight,
            final String severityWeight) {
        this.specificCategories = specificCategories == null ? null :
                specificCategories.map(Set::copyOf);
        this.maximumAge = maximumAge;
        this.includeUnknownTimes = includeUnknownTimes;
        this.proximityWeight = proximityWeight;
        this.recencyWeight = recencyWeight;
        this.categoryWeight = categoryWeight;
        this.severityWeight = severityWeight;
    }
}
