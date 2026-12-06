package org.example.citywatch.use_case.road_dashboard;

import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.RankingWeights;
import org.example.citywatch.entity.UserPreferences;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalDouble;

public class RoadRestrictionRanker {
    private static final double PROXIMITY_SCALE_METRES = 500.0;
    private static final long RECENCY_WINDOW_SECONDS =
            Duration.ofDays(7).getSeconds();

    public List<RankedRoadRestriction> rank(
            final List<NearbyRoadRestrictionMatch> matches,
            final UserPreferences preferences, final Instant now) {
        RankingWeights weights = preferences.getRankingWeights();
        double totalWeight = weights.getProximity() + weights.getRecency()
                + weights.getCategory() + weights.getSeverity();

        List<RankedRoadRestriction> ranked = new ArrayList<>();
        for (NearbyRoadRestrictionMatch match : matches) {
            Incident incident = match.getIncident();

            // A fixed scale makes the same distance score the same across
            // saved locations.
            double proximity = PROXIMITY_SCALE_METRES
                    / (PROXIMITY_SCALE_METRES + match.getDistanceMetres());
            double recency = recencyScore(incident, now);
            double category = incident.getCategory()
                    .filter(preferences.getCategories()::contains).isPresent() ?
                    1.0 : 0.0;
            OptionalDouble severity = severityScore(incident);

            // normalize custom weights
            double totalScore =
                    proximity * (weights.getProximity() / totalWeight)
                            + recency * (weights.getRecency() / totalWeight)
                            + category * (weights.getCategory() / totalWeight)
                            + severity.orElse(0.0) * (weights.getSeverity()
                            / totalWeight);

            ranked.add(new RankedRoadRestriction(
                    match, totalScore, proximity, recency, category, severity));
        }

        // Use the full incident key
        ranked.sort(
                Comparator.comparingDouble(RankedRoadRestriction::getTotalScore)
                        .reversed()
                        .thenComparing(result -> result.getMatch().getIncident()
                                .getKey().getSource().name())
                        .thenComparing(result -> result.getMatch().getIncident()
                                .getKey().getSourceRecordId()));

        return List.copyOf(ranked);
    }

    private static double recencyScore(final Incident incident, final Instant now) {
        // Keep timestamp selection consistent with the filter
        Optional<Instant> timestamp =
                incident.getSourceUpdatedAt().or(incident::getReportedAt);
        if (timestamp.isEmpty()) {
            return 0.0;
        }

        Duration age = Duration.between(timestamp.get(), now);
        double seconds = age.getSeconds() + age.getNano() / 1_000_000_000.0;
        double score = 1.0 - seconds / RECENCY_WINDOW_SECONDS;
        return Math.max(0.0, Math.min(1.0, score));
    }

    private static OptionalDouble severityScore(final Incident incident) {
        String severity = incident.getSeverity().orElse("").strip()
                .toLowerCase(Locale.ROOT);
        switch (severity) {
            case "none":
                return OptionalDouble.of(0.0);
            case "low":
                return OptionalDouble.of(1.0 / 3.0);
            case "medium":
                return OptionalDouble.of(2.0 / 3.0);
            case "high":
                return OptionalDouble.of(1.0);
            default:
                // An empty score preserves unknown severity separately from
                // a known "None".
                return OptionalDouble.empty();
        }
    }
}
