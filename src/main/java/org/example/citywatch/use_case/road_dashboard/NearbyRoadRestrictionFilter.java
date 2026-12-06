package org.example.citywatch.use_case.road_dashboard;

import org.example.citywatch.entity.Coordinates;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.SavedLocation;
import org.example.citywatch.entity.UserPreferences;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.IncidentSnapshot;
import org.example.citywatch.use_case.gateway.ProfileRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NearbyRoadRestrictionFilter {
    private static final double EARTH_RADIUS_METERS = 6_371_000;
    private final IncidentCache cache;
    private final ProfileRepository profileRepository;

    public NearbyRoadRestrictionFilter(final IncidentCache cache,
                                       final ProfileRepository profileRepository) {
        this.cache = cache;
        this.profileRepository = profileRepository;
    }

    private static boolean matchesPrefernces(final Incident incident,
                                             final Optional<String> selectedCategory,
                                             final UserPreferences preferences,
                                             final Instant now) {
        Optional<String> category = incident.getCategory();

        //  Checks for the exact category
        // Any incident with no category fails
        if (selectedCategory.isPresent() && !selectedCategory.equals(
                category)) {
            return false;
        }

        if (!preferences.getCategories().isEmpty() && category.filter(
                preferences::acceptsCategory).isEmpty()) {
            return false;
        }

        // Report can be old but recently updated, use updated time when
        // toronto supplies it otherwise use the original reported time
        Optional<Instant> timestamp =
                incident.getSourceUpdatedAt().or(incident::getReportedAt);
        if (timestamp.isEmpty()) {
            // userpreference decides wheather reports of unknown age appear
            return preferences.getIncludeUnknownTimes();
        }

        // Passing in 'now' lets tests use a fixed time. A report exactly as old
        // as the limit still qualifies
        Duration age = Duration.between(timestamp.get(), now);
        return preferences.getMaximumAge()
                .map(maximumAge -> age.compareTo(maximumAge) <= 0).orElse(true);

    }

    public List<NearbyRoadRestrictionMatch> findMatches(
            final Optional<String> selectedLocationId,
            final Optional<String> selectedCategory, final Instant now)
            throws DataAccessException {
        // This entry point loads the data for callers that only supply filters.
        Optional<UserProfile> profile = profileRepository.load();
        Optional<IncidentSnapshot> snapshot =
                cache.getLatestSnapshot(IncidentSource.TORONTO_ROAD);

        if (profile.isEmpty() || snapshot.isEmpty()) {
            return List.of();
        }

        return findMatches(profile.get(), snapshot.get(), selectedLocationId,
                selectedCategory, now);
    }

    // The dashboard already has the profile and snapshot, so it can pass
    // them here.
    List<NearbyRoadRestrictionMatch> findMatches(
            final UserProfile profile, final IncidentSnapshot snapshot,
            final Optional<String> selectedLocationId,
            final Optional<String> selectedCategory, final Instant now) {
        // When a location is selected, only that location's radius is eligible.
        List<SavedLocation> locations = new ArrayList<>();
        for (SavedLocation location : profile.getSavedLocations()) {
            if (selectedLocationId.isEmpty() || selectedLocationId.get()
                    .equals(location.getId())) {
                locations.add(location);
            }
        }

        // Apply the category and recency preferences before calculating
        // distances.
        UserPreferences preferences = profile.getPreferences();
        List<Incident> reports = new ArrayList<>();
        for (Incident incident : snapshot.getIncidents()) {
            if (matchesPrefernces(incident, selectedCategory, preferences,
                    now)) {
                reports.add(incident);
            }
        }

        return filterByDistance(reports, locations);
    }


    public List<NearbyRoadRestrictionMatch> filterByDistance(
            final List<Incident> incidents, final List<SavedLocation> locations) {
        List<NearbyRoadRestrictionMatch> matches = new ArrayList<>();

        for (Incident incident : incidents) {
            var coordinates = incident.getCoordinates();
            if (coordinates.isEmpty()) {
                continue;
            }

            NearbyRoadRestrictionMatch closest = null;
            for (SavedLocation location : locations) {
                double distance = distanceMetres(coordinates.get(),
                        location.getCoordinates());
                if (distance > location.getRadiusMetres()) {
                    continue;
                }
                if (closest == null || isCloser(location, distance, closest)) {
                    closest = new NearbyRoadRestrictionMatch(incident, location,
                            distance);
                }
            }
            if (closest != null) {
                matches.add(closest);
            }
        }
        return List.copyOf(matches);
    }

    private static boolean isCloser(final SavedLocation location, final double distance,
                                    final NearbyRoadRestrictionMatch closest) {
        int byDistance = Double.compare(distance, closest.getDistanceMetres());
        return byDistance < 0 || (byDistance == 0 &&
                location.getId().compareTo(closest.getMatchedLocation().getId())
                        < 0);
    }

    static double distanceMetres(final Coordinates first, final Coordinates second) {
        double firstLat = Math.toRadians(first.getLatitude());
        double secondLat = Math.toRadians(second.getLatitude());

        double deltaLat = secondLat - firstLat;
        double deltaLon =
                Math.toRadians(second.getLongitude() - first.getLongitude());

        double halfLat = Math.sin(deltaLat / 2);
        double halfLon = Math.sin(deltaLon / 2);

        double a = halfLat * halfLat
                + Math.cos(firstLat) * Math.cos(secondLat) * halfLon * halfLon;

        return 2 * EARTH_RADIUS_METERS * Math.asin(Math.min(1.0, Math.sqrt(a)));
    }
}
