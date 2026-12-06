package org.example.citywatch.use_case.road_restriction_details;

import org.example.citywatch.use_case.gateway.CachedIncident;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.ProfileRepository;

import java.util.Optional;

public final class RoadRestrictionDetailsInteractor
        implements RoadRestrictionDetailsInputBoundary {
    private final IncidentCache cache;
    private final ProfileRepository profiles;
    private final RoadRestrictionDetailsOutputBoundary output;

    public RoadRestrictionDetailsInteractor(final IncidentCache cache,
                                            final ProfileRepository profiles,
                                            final RoadRestrictionDetailsOutputBoundary output) {
        this.cache = cache;
        this.profiles = profiles;
        this.output = output;
    }

    @Override
    public void open(final RoadRestrictionDetailsInputData input) {
        try {
            // A refresh may have changed the report since the dashboard loaded.
            // Look it up by its stable key to get the latest cached
            // information.
            Optional<CachedIncident> found = cache.find(input.key);
            if (found.isEmpty()) {
                output.presentError("This road restriction is unavailable.");
                return;
            }

            // An unlisted report can still have last-known details in the
            // cache.
            CachedIncident cached = found.get();
            boolean bookmarked = profiles.load()
                    .map(profile -> profile.getBookmarks()
                            .containsKey(input.key))
                    .orElse(false);

            output.presentDetails(new RoadRestrictionDetailsOutputData(
                    cached.getIncident(), input, cached.getListed(),
                    bookmarked));
        } catch (DataAccessException exception) {
            output.presentError("Could not load road restriction details. "
                    + exception.getMessage());
        }
    }
}
