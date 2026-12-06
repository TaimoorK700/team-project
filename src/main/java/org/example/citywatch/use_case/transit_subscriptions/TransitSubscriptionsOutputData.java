package org.example.citywatch.use_case.transit_subscriptions;

import java.util.List;
import java.util.Objects;

/**
 * Result of a TTC subscriptions action, passed from the interactor to the
 * presenter.
 */
public final class TransitSubscriptionsOutputData {
    public static final String ROUTE = "ROUTE";
    public static final String STATION = "STATION";

    /**
     * Tell what happened, so the presenter can show the right feedback
     */
    public enum Outcome {
        LOADED,
        ADDED,
        ALREADY_SUBSCRIBED,
        REMOVED
    }

    public final Outcome outcome;
    public final List<ServiceRow> subscriptions;
            // routes and stations the user follows
    public final List<ServiceRow> available;
            // every route and station in the catalog

    /**
     * @param outcome       what happened
     * @param subscriptions the user's subscriptions, sorted by the interactor
     * @param available     all services from the TTC catalog
     */
    public TransitSubscriptionsOutputData(
            final Outcome outcome, final List<ServiceRow> subscriptions,
            final List<ServiceRow> available) {
        this.outcome = Objects.requireNonNull(outcome);
        this.subscriptions = List.copyOf(subscriptions);
        this.available = List.copyOf(available);
    }

    /**
     * One route or station as shown on screen
     */
    public static final class ServiceRow {
        public final String type;
        public final String serviceId;
        public final String displayName;

        public ServiceRow(final String type, final String serviceId, final String displayName) {
            this.type = type;
            this.serviceId = serviceId;
            this.displayName = displayName;
        }
    }
}
