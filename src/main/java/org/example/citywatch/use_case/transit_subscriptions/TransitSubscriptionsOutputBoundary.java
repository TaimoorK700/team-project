package org.example.citywatch.use_case.transit_subscriptions;

public interface TransitSubscriptionsOutputBoundary {
    void presentSubscriptions(
            TransitSubscriptionsOutputData data); // show the new state

    void presentError(
            String message);                              // show an error
    // message
}
