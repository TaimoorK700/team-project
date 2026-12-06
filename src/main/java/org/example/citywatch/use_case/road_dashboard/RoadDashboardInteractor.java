package org.example.citywatch.use_case.road_dashboard;

import org.example.citywatch.entity.EffectivePeriod;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.SavedLocation;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.IncidentSnapshot;
import org.example.citywatch.use_case.gateway.ProfileRepository;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.LocationOption;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.Period;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.RankedRow;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.State;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.TreeSet;

public final class RoadDashboardInteractor
        implements RoadDashboardInputBoundary {
    private final ProfileRepository profiles;
    private final IncidentCache cache;
    private final NearbyRoadRestrictionFilter filter;
    private final RoadRestrictionRanker ranker;
    private final Clock clock;
    private final RoadDashboardOutputBoundary output;
    private volatile List<RankedRoadRestriction> displayedResults = List.of();

    public Optional<NearbyRoadRestrictionMatch> findDisplayedMatch(
            final String sourceRecordId) {
        return displayedResults.stream()
                .map(RankedRoadRestriction::getMatch)
                .filter(match -> match.getIncident().getKey()
                        .getSourceRecordId()
                        .equals(sourceRecordId))
                .findFirst();
    }

    public RoadDashboardInteractor(final ProfileRepository profiles,
                                   final IncidentCache cache,
                                   final NearbyRoadRestrictionFilter filter,
                                   final RoadRestrictionRanker ranker, final Clock clock,
                                   final RoadDashboardOutputBoundary output) {
        this.profiles = profiles;
        this.cache = cache;
        this.filter = filter;
        this.ranker = ranker;
        this.clock = clock;
        this.output = output;
    }

    @Override
    public void load(final RoadDashboardInputData input) {
        displayedResults = List.of();
        try {
            output.present(buildPage(input));
        } catch (DataAccessException exception) {
            output.presentError(exception.getMessage());
        }
    }

    private RoadDashboardOutputData buildPage(final RoadDashboardInputData input)
            throws DataAccessException {
        UserProfile profile =
                profiles.load().orElseGet(() -> UserProfile.empty("local"));
        List<SavedLocation> locations = profile.getSavedLocations();

        // If the selected location was deleted in another tab, switch back
        // to All.
        Optional<String> selectedLocation =
                input.selectedLocationId.filter(id ->
                        locations.stream().anyMatch(
                                location -> location.getId().equals(id)));
        Optional<String> selectedCategory = input.selectedCategory;

        List<LocationOption> locationOptions = new ArrayList<>();
        for (SavedLocation location : locations) {
            locationOptions.add(
                    new LocationOption(location.getId(), location.getLabel()));
        }

        if (locations.isEmpty()) {
            return new RoadDashboardOutputData(State.NO_SAVED_LOCATIONS,
                    selectedLocation,
                    selectedCategory, locationOptions, List.of(), List.of(),
                    Optional.empty());
        }

        Optional<IncidentSnapshot> cached =
                cache.getLatestSnapshot(IncidentSource.TORONTO_ROAD);
        if (cached.isEmpty()) {
            List<String> categories =
                    selectedCategory.map(List::of).orElseGet(List::of);
            return new RoadDashboardOutputData(State.REPORTS_NOT_LOADED,
                    selectedLocation,
                    selectedCategory, locationOptions, categories, List.of(),
                    Optional.empty());
        }

        IncidentSnapshot snapshot = cached.get();
        TreeSet<String> categories = new TreeSet<>();
        snapshot.getIncidents().forEach(
                report -> report.getCategory().ifPresent(categories::add));
        selectedCategory.ifPresent(categories::add);

        Instant now = clock.instant();
        var matches = filter.findMatches(profile, snapshot, selectedLocation,
                selectedCategory, now);
        List<RankedRoadRestriction> ranked =
                ranker.rank(matches, profile.getPreferences(), now);

        List<RankedRow> rows = new ArrayList<>();
        for (RankedRoadRestriction result : ranked) {
            rows.add(toOutputRow(result.getMatch()));
        }
        displayedResults = List.copyOf(ranked);
        State state = rows.isEmpty() ? State.NO_MATCHES : State.RESULTS;
        return new RoadDashboardOutputData(state, selectedLocation,
                selectedCategory,
                locationOptions, List.copyOf(categories), rows,
                Optional.of(snapshot.getRetrievedAt()));
    }

    private static RankedRow toOutputRow(final NearbyRoadRestrictionMatch match) {
        Incident report = match.getIncident();

        List<Period> periods = new ArrayList<>();
        for (EffectivePeriod period : report.getEffectivePeriods()) {
            periods.add(new Period(period.getStart(), period.getEnd()));
        }

        return new RankedRow(
                report.getKey().getSourceRecordId(),
                report.getTitle(),
                report.getStreet(),
                match.getMatchedLocation().getLabel(),
                match.getDistanceMetres(),
                report.getSourceUpdatedAt(),
                report.getReportedAt(),
                periods);
    }
}

