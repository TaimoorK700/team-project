package org.example.citywatch.use_case.transit_subscriptions;

import org.example.citywatch.entity.TransitSubscription;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.ProfileRepository;
import org.example.citywatch.use_case.gateway.TransitCatalog;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsOutputData.ServiceRow;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Lets the user view, follow/unfollow TTC routes and stations.
 * Checks choices against the TTC catalog and saves them in the user's profile.
 */
public final class TransitSubscriptionsInteractor
        implements TransitSubscriptionsInputBoundary {
    private final ProfileRepository profiles;
            // where subscriptions are saved
    private final TransitCatalog catalog;
            // all valid routes and stations
    private final TransitSubscriptionsOutputBoundary output;    // the presenter

    public TransitSubscriptionsInteractor(final ProfileRepository profiles,
                                          final TransitCatalog catalog,
                                          final TransitSubscriptionsOutputBoundary output) {
        this.profiles = profiles;
        this.catalog = catalog;
        this.output = output;
    }

    @Override
    public void load() {
        TransitSubscriptionsOutputData data;
        try {
            data = buildOutput(TransitSubscriptionsOutputData.Outcome.LOADED,
                    loadProfile());
        } catch (DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        output.presentSubscriptions(data);
    }

    @Override
    public void add(final TransitSubscriptionsInputData input) {
        TransitSubscriptionsOutputData data;
        try {
            TransitSubscription.Type type = checkInput(input);

            // Only services that exist in the catalog can be followed
            Optional<TransitSubscription> found =
                    catalog.find(type, input.serviceId);
            if (found.isEmpty()) {
                output.presentError(
                        "Unknown TTC route or station: " + input.serviceId);
                return;
            }

            // Save the catalog's version, which has the display name and
            // stop ids
            TransitSubscription service = found.get();
            UserProfile profile = loadProfile();

            if (profile.getTransitSubscriptions().contains(service)) {
                // Already followed: keep the single saved entry, just tell
                // the user
                data = buildOutput(
                        TransitSubscriptionsOutputData.Outcome.ALREADY_SUBSCRIBED,
                        profile);
            } else {
                // The profile's set can't be changed, so copy it, add, and
                // save a new profile
                Set<TransitSubscription> updatedSet =
                        new HashSet<>(profile.getTransitSubscriptions());
                updatedSet.add(service);
                UserProfile updatedProfile =
                        profile.withTransitSubscriptions(updatedSet);
                profiles.save(updatedProfile);
                data = buildOutput(TransitSubscriptionsOutputData.Outcome.ADDED,
                        updatedProfile);
            }
        } catch (IllegalArgumentException | DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        // Update the screen only after saving succeeds
        output.presentSubscriptions(data);
    }

    @Override
    public void remove(final TransitSubscriptionsInputData input) {
        TransitSubscriptionsOutputData data;
        try {
            TransitSubscription.Type type = checkInput(input);
            UserProfile profile = loadProfile();

            // Keep every subscription except the one with the same type and id
            Set<TransitSubscription> updatedSet = new HashSet<>();
            for (TransitSubscription subscription :
                    profile.getTransitSubscriptions()) {
                boolean same = subscription.getType() == type
                        && subscription.getServiceId().equals(input.serviceId);
                if (!same) {
                    updatedSet.add(subscription);
                }
            }

            if (updatedSet.size() == profile.getTransitSubscriptions().size()) {
                // Nothing was removed (e.g. double click): no need to save,
                // no error
                data = buildOutput(
                        TransitSubscriptionsOutputData.Outcome.REMOVED,
                        profile);
            } else {
                UserProfile updated =
                        profile.withTransitSubscriptions(updatedSet);
                profiles.save(updated);
                data = buildOutput(
                        TransitSubscriptionsOutputData.Outcome.REMOVED,
                        updated);
            }
        } catch (IllegalArgumentException | DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        output.presentSubscriptions(data);
    }

    /**
     * Verify user input.
     */
    private static TransitSubscription.Type checkInput(
            final TransitSubscriptionsInputData input) {
        if (input == null || input.type == null || input.serviceId == null
                || input.serviceId.isBlank()) {
            throw new IllegalArgumentException("Select a route or station.");
        }
        try {
            // The outer layers send plain text, so only the interactor turns
            // it into the entity's Type
            return TransitSubscription.Type.valueOf(input.type);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Select a route or station.");
        }
    }

    /**
     * Loads the saved profile, or an empty profile if nothing has been saved
     * yet.
     */
    private UserProfile loadProfile() throws DataAccessException {
        return profiles.load().orElseGet(() -> UserProfile.empty("local"));
    }

    /**
     * Builds the result for the presenter.
     *
     * @param outcome what happened
     * @param profile the profile whose subscriptions are shown
     * @return the outcome, the user's subscriptions (rooutes first, then by
     * name), and the full catalog
     * @throws DataAccessException if the TTC catalog can't be read
     */
    private TransitSubscriptionsOutputData buildOutput(
            final TransitSubscriptionsOutputData.Outcome outcome, final UserProfile profile)
            throws DataAccessException {
        List<TransitSubscription> sorted =
                new ArrayList<>(profile.getTransitSubscriptions());
        sorted.sort(Comparator.comparing(TransitSubscription::getType)
                .thenComparing(TransitSubscription::getDisplayName));
        return new TransitSubscriptionsOutputData(outcome, toRows(sorted),
                toRows(catalog.listServices()));
    }

    private static List<ServiceRow> toRows(final List<TransitSubscription> services) {
        List<ServiceRow> rows = new ArrayList<>();
        for (TransitSubscription service : services) {
            rows.add(new ServiceRow(service.getType().name(),
                    service.getServiceId(), service.getDisplayName()));
        }
        return rows;
    }
}
