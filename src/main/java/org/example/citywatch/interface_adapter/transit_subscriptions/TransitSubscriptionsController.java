package org.example.citywatch.interface_adapter.transit_subscriptions;

import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsInputBoundary;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsInputData;

/**
 * Turns button clicks on the TTC subscriptions screen into interactor calls.
 */
public final class TransitSubscriptionsController {
    private final TransitSubscriptionsInputBoundary interactor;

    public TransitSubscriptionsController(
            TransitSubscriptionsInputBoundary interactor) {
        this.interactor = interactor;
    }

    /**
     * Called when the screen opens.
     */
    public void load() {
        interactor.load();
    }

    /**
     * Called when the user presses Add.
     */
    public void add(String type, String serviceId) {
        interactor.add(new TransitSubscriptionsInputData(type, serviceId));
    }

    /**
     * Called when the user presses Remove.
     */
    public void remove(String type, String serviceId) {
        interactor.remove(new TransitSubscriptionsInputData(type, serviceId));
    }
}
