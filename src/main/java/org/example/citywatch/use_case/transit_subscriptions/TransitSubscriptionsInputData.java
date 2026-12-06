package org.example.citywatch.use_case.transit_subscriptions;

public final class TransitSubscriptionsInputData {
    public final String type;    // ROUTE or STATION
    public final String serviceId;
            // e.g., "1" or "Finch West Station"

    public TransitSubscriptionsInputData(final String type, final String serviceId) {
        this.type = type;
        this.serviceId = serviceId;
    }
}
