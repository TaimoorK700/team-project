package org.example.citywatch.use_case.incident_preferences;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;

public final class IncidentPreferencesOutputData {
    public final Set<String> categories;
    public final Optional<Duration> maximumAge;
    public final boolean includeUnknownTimes;
    public final double proximityWeight;
    public final double recencyWeight;
    public final double categoryWeight;
    public final double severityWeight;
    public final boolean saved;

    public IncidentPreferencesOutputData(
            Set<String> categories, Optional<Duration> maximumAge,
            boolean includeUnknownTimes,
            double proximityWeight, double recencyWeight, double categoryWeight,
            double severityWeight,
            boolean saved) {
        this.categories = Set.copyOf(categories);
        this.maximumAge = maximumAge;
        this.includeUnknownTimes = includeUnknownTimes;
        this.proximityWeight = proximityWeight;
        this.recencyWeight = recencyWeight;
        this.categoryWeight = categoryWeight;
        this.severityWeight = severityWeight;
        this.saved = saved;
    }
}
