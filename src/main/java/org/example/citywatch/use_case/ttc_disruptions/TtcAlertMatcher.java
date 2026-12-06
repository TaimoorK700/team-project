package org.example.citywatch.use_case.ttc_disruptions;

import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.TransitScope;
import org.example.citywatch.entity.TransitSubscription;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Decide which TTC alerts affect the user's route and station subsciptions.
 */
public class TtcAlertMatcher {

    /**
     * Sorts alerts into two groups: matches and adversories.
     * matches: alerts that affect at least one subscription with the
     * subscriptions it affects
     * adversories: general alerts with no route or stop being affected (e.g
     * ., "service changes this weekend")
     *
     * @param alerts          TTC alerts to sort
     * @param subscriptionSet user's route and stations subscriptions
     * @return Result object with subscription and alert matches and gneral
     * advisories.
     */
    public Result match(final List<Incident> alerts,
                        final Set<TransitSubscription> subscriptionSet) {

        List<Match> matches = new ArrayList<>();
        List<Incident> generalAdvisories = new ArrayList<>();

        for (Incident alert : alerts) {
            if (isNoEffect(alert)) {
                continue;
            }

            Set<TransitSubscription> affectedSubscriptions =
                    new LinkedHashSet<>();
            boolean general = false;

            for (TransitScope scope : alert.getTransitScopes()) {
                if (scope.isGeneralAdvisory()) {
                    general = true;
                }

                for (TransitSubscription subscription : subscriptionSet) {
                    if (affects(scope, subscription)) {
                        affectedSubscriptions.add(subscription);
                    }
                }
            }
            if (!affectedSubscriptions.isEmpty()) {
                matches.add(new Match(alert, affectedSubscriptions));
            } else if (general) {
                generalAdvisories.add(alert);
            }
        }
        return new Result(matches, generalAdvisories);
    }

    static boolean isNoEffect(final Incident alert) {
        return "NO_EFFECT".equals(alert.getCategory().orElse(null));
    }

    /**
     * Checks whether one scope of an alert affects one subscription.
     * <p>
     * Route subscription: the scope's route id equals the subscribed route id.
     * Alert about one stop(station) of the route still reaches route
     * subscribers.
     * (e.g., a Line 1 subscription matches scope (1, 13820) and scope (1, no
     * stop), but not (no route, 13848))
     * <p>
     * Station subscription: the scope's stop id is one of the station's
     * platform stop ids.
     * (e.g., Leslie Station {13848, 13847} matches scope (no route, 13848))
     *
     * @param scope        one place the alert affects (route and/or stop)
     * @param subscription one route or station the user follows
     * @return true if the scope affects the subscription
     */
    static boolean affects(final TransitScope scope,
                           final TransitSubscription subscription) {
        if (subscription.getType() == TransitSubscription.Type.ROUTE) {
            return scope.getRouteId().isPresent() && scope.getRouteId().get()
                    .equals(subscription.getServiceId());
        }
        return scope.getStopId().isPresent()
                && subscription.getAssociatedStopIds()
                .contains(scope.getStopId().get());
    }

    /**
     * An alert and the set of subscriptions it affects.
     */
    public static final class Match {
        public final Incident alert;
        public final Set<TransitSubscription> affected;

        private Match(final Incident alert, final Set<TransitSubscription> affected) {
            this.alert = alert;
            this.affected = Set.copyOf(affected);
        }
    }

    /**
     * Subscription matches and general advisories separetely as lists.
     */
    public static final class Result {
        public final List<Match> matches;
        public final List<Incident> generalAdvisories;

        private Result(final List<Match> matches, final List<Incident> generalAdvisories) {
            this.matches = List.copyOf(matches);
            this.generalAdvisories = List.copyOf(generalAdvisories);
        }
    }
}
