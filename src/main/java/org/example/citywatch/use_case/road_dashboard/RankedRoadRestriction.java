package org.example.citywatch.use_case.road_dashboard;

import java.util.OptionalDouble;

public final class RankedRoadRestriction {
    private final NearbyRoadRestrictionMatch match;
    private final double totalScore;
    private final double proximityScore;
    private final double recencyScore;
    private final double categoryScore;
    private final OptionalDouble severityScore;

    RankedRoadRestriction(final NearbyRoadRestrictionMatch match, final double totalScore,
                          final double proximityScore, final double recencyScore,
                          final double categoryScore, final OptionalDouble severityScore) {
        this.match = match;
        this.totalScore = totalScore;
        this.proximityScore = proximityScore;
        this.recencyScore = recencyScore;
        this.categoryScore = categoryScore;
        this.severityScore = severityScore;
    }

    public NearbyRoadRestrictionMatch getMatch() {
        return match;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public double getProximityScore() {
        return proximityScore;
    }

    public double getRecencyScore() {
        return recencyScore;
    }

    public double getCategoryScore() {
        return categoryScore;
    }

    public OptionalDouble getSeverityScore() {
        return severityScore;
    }
}
