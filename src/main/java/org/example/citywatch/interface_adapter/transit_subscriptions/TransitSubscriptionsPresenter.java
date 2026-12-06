package org.example.citywatch.interface_adapter.transit_subscriptions;

import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsViewModel.ServiceItem;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsOutputBoundary;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsOutputData;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsOutputData.ServiceRow;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Turns interactor results into text for the TTC subscriptions screen.
 */
public final class TransitSubscriptionsPresenter
        implements TransitSubscriptionsOutputBoundary {
    private final TransitSubscriptionsViewModel viewModel;

    public TransitSubscriptionsPresenter(
            final TransitSubscriptionsViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel);
    }

    @Override
    public void presentSubscriptions(final TransitSubscriptionsOutputData data) {
        List<ServiceItem> subscriptions = toItems(data.subscriptions);
        List<ServiceItem> available = toItems(data.available);
        String message = messageFor(data.outcome);
        onEventThread(
                () -> viewModel.showSubscriptions(subscriptions, available,
                        message));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    // ---------- helpers ----------

    /**
     * Formats each row with a "Route: " or "Station: " label.
     */
    private static List<ServiceItem> toItems(final List<ServiceRow> rows) {
        List<ServiceItem> items = new ArrayList<>();
        for (ServiceRow row : rows) {
            items.add(new ServiceItem(row.type, row.serviceId, labelFor(row)));
        }
        return items;
    }

    /**
     * e.g. "Route: 29 Dufferin" or "Station: Finch West Station".
     */
    private static String labelFor(final ServiceRow row) {
        if (TransitSubscriptionsOutputData.ROUTE.equals(row.type)) {
            return "Route: " + row.displayName;
        }
        return "Station: " + row.displayName;
    }

    /**
     * Chooses the feedback message shown after an action.
     */
    private static String messageFor(
            final TransitSubscriptionsOutputData.Outcome outcome) {
        switch (outcome) {
            case ADDED:
                return "Subscription added.";
            case ALREADY_SUBSCRIBED:
                return "You already follow this route or station.";
            case REMOVED:
                return "Subscription removed.";
            case LOADED:
            default:
                return "";
        }
    }

    /**
     * Runs the update on the Swing thread. If not on that thread, queues it.
     */
    private static void onEventThread(final Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
