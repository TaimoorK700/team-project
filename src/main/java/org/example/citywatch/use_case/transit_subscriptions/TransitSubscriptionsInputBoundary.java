package org.example.citywatch.use_case.transit_subscriptions;

public interface TransitSubscriptionsInputBoundary {
    void load();                                        // View the screen:
    // show the catalog and saved subscriptions

    void add(
            TransitSubscriptionsInputData input);      // Follow a route or
    // station

    void remove(
            TransitSubscriptionsInputData input);             // Unfollow a
    // route or station
}
