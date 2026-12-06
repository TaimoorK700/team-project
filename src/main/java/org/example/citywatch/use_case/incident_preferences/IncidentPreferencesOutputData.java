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
            final Set<String> categories, final Optional<Duration> maximumAge,
            final boolean includeUnknownTimes,
            final double proximityWeight, final double recencyWeight, final double categoryWeight,
            final double severityWeight,
            final boolean saved) {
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
