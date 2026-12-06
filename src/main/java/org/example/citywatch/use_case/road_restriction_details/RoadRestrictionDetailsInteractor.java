package org.example.citywatch.use_case.road_restriction_details;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentKey;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.use_case.gateway.CachedIncident;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.ProfileRepository;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsOutputData.Period;

import java.util.Optional;

public final class RoadRestrictionDetailsInteractor
        implements RoadRestrictionDetailsInputBoundary {
    private final IncidentCache cache;
    private final ProfileRepository profiles;
    private final RoadRestrictionDetailsOutputBoundary output;

    public RoadRestrictionDetailsInteractor(
            IncidentCache cache, ProfileRepository profiles,
            RoadRestrictionDetailsOutputBoundary output) {
        this.cache = cache;
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void open(final RoadRestrictionDetailsInputData input) {
        try {
            IncidentKey key = new IncidentKey(IncidentSource.TORONTO_ROAD, input.sourceRecordId);
            Optional<CachedIncident> found = cache.find(key);
            if (found.isEmpty()) {
                output.presentError("This road restriction is unavailable.");
                return;
            }

            CachedIncident cached = found.get();
            boolean bookmarked = profiles.load()
                    .map(profile -> profile.getBookmarks().containsKey(key))
                    .orElse(false);

            Incident report = cached.getIncident();
            List<Period> periods = report.getEffectivePeriods().stream()
                    .map(period -> new Period(period.getStart(), period.getEnd()))
                    .collect(Collectors.toList());

            output.presentDetails(new RoadRestrictionDetailsOutputData(
                    key.getSourceRecordId(), report.getTitle(), report.getStreet(),
                    report.getDescription(), report.getSourceUpdatedAt(), periods,
                    input.matchedLocationId, input.matchedLocationLabel, input.distanceMetres,
                    cached.getListed(), bookmarked));
        } catch (DataAccessException exception) {
            output.presentError("Could not load road restriction details. "
                    + exception.getMessage());
        }
    }
}
