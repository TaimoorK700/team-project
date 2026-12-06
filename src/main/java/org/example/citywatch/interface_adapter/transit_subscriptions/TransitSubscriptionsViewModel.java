package org.example.citywatch.interface_adapter.transit_subscriptions;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

/**
 * What the TTC subscriptions screen shows. The view listens for changes and
 * redraws.
 */
public final class TransitSubscriptionsViewModel {
    public static final String SUBSCRIPTIONS_PROPERTY = "subscriptions";
    public static final String ERROR_PROPERTY = "error";

    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private List<ServiceItem> subscriptions = List.of();
            // what the user follows
    private List<ServiceItem> available = List.of();
            // choices for the selector
    private String message = "";
            // feedback for the last action
    private String error = "";

    public List<ServiceItem> getSubscriptions() {
        return subscriptions;
    }

    public List<ServiceItem> getAvailable() {
        return available;
    }

    public String getMessage() {
        return message;
    }

    public String getError() {
        return error;
    }

    /**
     * Replaces both lists and the message, clears any error, and tells the
     * view to redraw.
     */
    public void showSubscriptions(final List<ServiceItem> subscriptions,
                                  final List<ServiceItem> available, final String message) {
        this.subscriptions = List.copyOf(subscriptions);
        this.available = List.copyOf(available);
        this.message = Objects.requireNonNull(message);
        this.error = "";
        changes.firePropertyChange(SUBSCRIPTIONS_PROPERTY, null,
                this.subscriptions);
    }

    /**
     * Shows an error and keeps the current lists.
     */
    public void showError(final String message) {
        this.error = Objects.requireNonNull(message);
        changes.firePropertyChange(ERROR_PROPERTY, null, message);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /**
     * One route or station.
     */
    public static final class ServiceItem {
        public final String type;   // sent back to the controller on add/remove
        public final String serviceId;
                // sent back to the controller on add/remove
        public final String label;
                // text shown to the user, e.g. "Station: Finch West Station"

        public ServiceItem(final String type, final String serviceId, final String label) {
            this.type = Objects.requireNonNull(type);
            this.serviceId = Objects.requireNonNull(serviceId);
            this.label = Objects.requireNonNull(label);
        }

        /**
         * JList shows this text for each item.
         */
        @Override
        public String toString() {
            return label;
        }
    }
}
