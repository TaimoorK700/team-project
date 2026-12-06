package org.example.citywatch.view.transit_subscriptions;

import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsController;
import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsViewModel;
import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsViewModel.ServiceItem;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;

/**
 * Screen for adding, removing and/or viewing TTC Subscriptions.
 */
public final class TransitSubscriptionsView extends JPanel {
    private final TransitSubscriptionsController controller;
    private final TransitSubscriptionsViewModel viewModel;

    // Left side: search box & catalog list
    private final JTextField searchField = new JTextField();
    private final DefaultListModel<ServiceItem> availableModel =
            new DefaultListModel<>();
    private final JList<ServiceItem> availableList =
            new JList<>(availableModel);
    private final JButton followButton = new JButton("Follow");

    // Right side: the user's subscriptions
    private final DefaultListModel<ServiceItem> subscriptionModel =
            new DefaultListModel<>();
    private final JList<ServiceItem> subscriptionList =
            new JList<>(subscriptionModel);
    private final JButton unfollowButton = new JButton("Unfollow");

    // Bottom: feedback and errors
    private final JLabel messageLabel = new JLabel(" ");
    private final JTextArea errorArea = new JTextArea(2, 40);

    private boolean busy;
            // true while a background action is running, so buttons can't be
    // pressed until it finishes

    public TransitSubscriptionsView(final TransitSubscriptionsController controller,
                                    final TransitSubscriptionsViewModel viewModel) {
        super(new BorderLayout(12, 12));
        this.controller = Objects.requireNonNull(controller);
        this.viewModel = Objects.requireNonNull(viewModel);

        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(800, 450));

        // Let user to only select one at a time
        availableList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        subscriptionList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);

        // Left column
        JPanel searchRow = new JPanel(new BorderLayout(6, 0));
        searchRow.add(new JLabel("Search:"), BorderLayout.WEST);
        searchRow.add(searchField, BorderLayout.CENTER);

        JPanel left = new JPanel(new BorderLayout(0, 6));
        left.add(searchRow, BorderLayout.NORTH);
        left.add(new JScrollPane(availableList), BorderLayout.CENTER);
        left.add(followButton, BorderLayout.SOUTH);

        // Right column
        JPanel right = new JPanel(new BorderLayout(0, 6));
        right.add(new JLabel("Your TTC subscriptions"), BorderLayout.NORTH);
        right.add(new JScrollPane(subscriptionList), BorderLayout.CENTER);
        right.add(unfollowButton, BorderLayout.SOUTH);

        JPanel columns = new JPanel(new GridLayout(1, 2, 12, 0));
        columns.add(left);
        columns.add(right);
        add(columns, BorderLayout.CENTER);

        // Bottom: message + error
        errorArea.setEditable(false);
        errorArea.setFocusable(false);
        errorArea.setOpaque(false);
        errorArea.setLineWrap(true);
        errorArea.setWrapStyleWord(true);
        errorArea.setForeground(new Color(160, 0, 0));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(messageLabel, BorderLayout.NORTH);
        bottom.add(errorArea, BorderLayout.SOUTH);
        add(bottom, BorderLayout.SOUTH);

        // Re-filter the left list every time the search text changes
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(final DocumentEvent e) {
                showAvailable();
            }

            @Override
            public void removeUpdate(final DocumentEvent e) {
                showAvailable();
            }

            @Override
            public void changedUpdate(final DocumentEvent e) {
                showAvailable();
            }
        });

        // Buttons send the selected item's type and id to the controller
        followButton.addActionListener(event -> {
            ServiceItem selected = availableList.getSelectedValue();
            if (selected != null) {
                runAsync(() -> controller.add(selected.type,
                        selected.serviceId));
            }
        });
        unfollowButton.addActionListener(event -> {
            ServiceItem selected = subscriptionList.getSelectedValue();
            if (selected != null) {
                runAsync(() -> controller.remove(selected.type,
                        selected.serviceId));
            }
        });

        availableList.addListSelectionListener(event -> updateControls());
        subscriptionList.addListSelectionListener(event -> updateControls());

        // Redraw when the view model changes
        viewModel.addPropertyChangeListener(event -> {
            if (TransitSubscriptionsViewModel.SUBSCRIPTIONS_PROPERTY.equals(
                    event.getPropertyName())) {
                showAvailable();
                subscriptionModel.clear();
                for (ServiceItem item : viewModel.getSubscriptions()) {
                    subscriptionModel.addElement(item);
                }
                messageLabel.setText(viewModel.getMessage().isEmpty() ? " " :
                        viewModel.getMessage());
            }
            errorArea.setText(viewModel.getError());
            updateControls();
        });

        updateControls();
    }

    /**
     * Asks for the catalog and saved subscriptions. Call once when the app
     * starts.
     */
    public void loadSubscriptions() {
        runAsync(controller::load);
    }

    /**
     * Fills the left list with catalog items whose label contains the search
     * text (ignoring case).
     */
    private void showAvailable() {
        String query = searchField.getText().trim().toLowerCase(Locale.ROOT);
        availableModel.clear();
        for (ServiceItem item : viewModel.getAvailable()) {
            if (item.label.toLowerCase(Locale.ROOT).contains(query)) {
                availableModel.addElement(item);
            }
        }
    }

    /**
     * Buttons only work when something is selected and nothing else is running.
     */
    private void updateControls() {
        followButton.setEnabled(
                !busy && availableList.getSelectedValue() != null);
        unfollowButton.setEnabled(
                !busy && subscriptionList.getSelectedValue() != null);
    }

    /**
     * Runs the action off the Swing thread so the window doesn't freeze
     * while files are read or saved.
     */
    private void runAsync(final Runnable action) {
        if (busy) {
            return;
        }
        busy = true;
        updateControls();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                action.run();
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    viewModel.showError("Operation interrupted. Please retry.");
                } catch (ExecutionException exception) {
                    viewModel.showError("Unexpected failure. Please retry: "
                            + exception.getCause().getMessage());
                } finally {
                    busy = false;
                    updateControls();
                }
            }
        }.execute();
    }
}
