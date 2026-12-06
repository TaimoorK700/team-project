package org.example.citywatch.view.road_dashboard;

import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsController;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsViewModel;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardController;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel.Page;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel.Row;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.HierarchyEvent;
import java.util.Optional;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class RoadDashboardView extends JPanel {
    private final RoadDashboardController controller;
    private final RoadDashboardViewModel viewModel;
    private final RefreshReportsController refreshController;
    private final RefreshReportsViewModel refreshViewModel;
    private final Consumer<String> onOpen;

    private final JComboBox<Choice> locations = new JComboBox<>();
    private final JComboBox<Choice> categories = new JComboBox<>();
    private final DefaultListModel<Row> rows = new DefaultListModel<>();
    private final JList<Row> reports = new JList<>(rows);
    private final JButton openButton = new JButton("Open details");
    private final JButton refreshButton = new JButton("Refresh");
    private final JLabel summary = new JLabel(" ");
    private final JLabel refreshStatus = new JLabel(" ");
    private boolean rendering;
    private boolean loading;
    private boolean reloadPending;
    private boolean refreshing;

    public RoadDashboardView(final RoadDashboardController controller,
                             final RoadDashboardViewModel viewModel,
                             final RefreshReportsController refreshController,
                             final RefreshReportsViewModel refreshViewModel,
                             final Consumer<String> onOpen) {
        super(new BorderLayout(8, 8));
        this.controller = controller;
        this.viewModel = viewModel;
        this.refreshController = refreshController;
        this.refreshViewModel = refreshViewModel;
        this.onOpen = onOpen;

        // Set up the selectors above the results and the status messages below.
        setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
        locations.addItem(Choice.all("All locations"));
        categories.addItem(Choice.all("All types"));
        JPanel controls = new JPanel();
        controls.add(new JLabel("Saved location"));
        controls.add(locations);
        controls.add(new JLabel("Restriction type"));
        controls.add(categories);
        controls.add(refreshButton);
        controls.add(openButton);
        add(controls, BorderLayout.NORTH);

        // Show the presenter's row text and allow one report to be selected
        // at a time.
        reports.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();
        reports.setCellRenderer((list, row, index, selected, focus) -> {
            Component cell =
                    renderer.getListCellRendererComponent(list, "", index,
                            selected, focus);
            JLabel label = (JLabel) cell;
            label.putClientProperty("html.disable", Boolean.TRUE);
            label.setText(row == null ? "" : row.text);
            return label;
        });
        add(new JScrollPane(reports), BorderLayout.CENTER);

        JPanel messages = new JPanel(new BorderLayout());
        messages.add(summary, BorderLayout.NORTH);
        messages.add(refreshStatus, BorderLayout.SOUTH);
        add(messages, BorderLayout.SOUTH);

        // Filter changes reload the dashboard. Open details forwards the
        // original match.
        locations.addActionListener(event -> filterChanged());
        categories.addActionListener(event -> filterChanged());
        reports.addListSelectionListener(event -> updateControls());
        openButton.addActionListener(event -> {
            Row selected = reports.getSelectedValue();
            if (selected != null) {
                onOpen.accept(selected.sourceRecordId);
            }
        });
        refreshButton.addActionListener(event -> startRefresh());

        // A shared refresh can finish even if it was started from another
        // feature.
        viewModel.addPropertyChangeListener(event -> render());
        refreshViewModel.addPropertyChangeListener(event -> {
            if (RefreshReportsViewModel.REFRESH_PROPERTY.equals(
                    event.getPropertyName())) {
                refreshing = false;
                updateRefreshStatus();
                loadDashboard();
            }
        });

        // Re-read the profile when this tab becomes visible so changes made
        // in the
        // Saved Locations or Incident Preferences tab take effect here too.
        addHierarchyListener(event -> {
            if ((event.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0
                    && isShowing()) {
                loadDashboard();
            }
        });
        updateControls();
    }

    private void filterChanged() {
        if (!rendering) {
            loadDashboard();
        }
    }

    public void loadDashboard() {
        // Keep file reads off Swing's event thread. If a refresh finishes
        // during
        // a load, schedule one more read when the current request finishes.
        if (loading) {
            reloadPending = true;
            return;
        }
        loading = true;
        Optional<String> location = selectedId(locations);
        Optional<String> category = selectedId(categories);
        updateControls();

        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() {
                controller.load(location, category);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    summary.setText("Dashboard loading was interrupted.");
                } catch (ExecutionException exception) {
                    summary.setText("Could not load the dashboard.");
                } finally {
                    SwingUtilities.invokeLater(() -> {
                        loading = false;
                        updateControls();
                        if (reloadPending) {
                            reloadPending = false;
                            loadDashboard();
                        }
                    });
                }
            }
        }.execute();
    }

    private void render() {
        Page page = viewModel.getPage();
        if (page != null && viewModel.getError().isEmpty()) {
            // Rebuilding a dropdown fires selection events. Suppress those
            // events because this page already reflects the returned selection.
            rendering = true;
            try {
                locations.removeAllItems();
                locations.addItem(Choice.all("All locations"));
                page.locations.forEach(location -> locations.addItem(
                        new Choice(Optional.of(location.id), location.label)));
                select(locations, page.selectedLocationId);

                categories.removeAllItems();
                categories.addItem(Choice.all("All types"));
                page.categories.forEach(category ->
                        categories.addItem(new Choice(Optional.of(category),
                                categoryLabel(category))));
                select(categories, page.selectedCategory);

                rows.clear();
                page.rows.forEach(rows::addElement);
            } finally {
                rendering = false;
            }
            summary.setText(page.message);
        } else if (!viewModel.getError().isEmpty()) {
            rows.clear();
            summary.setText(viewModel.getError());
        }

        updateRefreshStatus();
        updateControls();
    }

    private void startRefresh() {
        // The shared controller runs live requests in the background and
        // rejects overlaps.
        if (refreshController.refresh()) {
            refreshing = true;
            updateRefreshStatus();
            updateControls();
        }
    }

    private void updateRefreshStatus() {
        if (refreshing) {
            refreshStatus.setText("Refreshing road restrictions...");
            return;
        }

        Page page = viewModel.getPage();
        String cachedTime = page == null ? "" : page.lastRetrievedText;
        String text = refreshViewModel.getStatus("TORONTO_ROAD")
                .map(status -> {
                    // If the refresh result lacks a timestamp, use the
                    // dashboard snapshot's time.
                    if (!status.refreshed && status.lastRetrievedText.isEmpty()
                            && !cachedTime.isEmpty()) {
                        return status.statusText + " Last successful retrieval "
                                + cachedTime + ".";
                    }
                    return status.statusText;
                })
                .orElse(cachedTime.isEmpty() ? " " :
                        "Last successful retrieval " + cachedTime + ".");
        refreshStatus.setText(text);
    }

    private void updateControls() {
        // Disable controls whose actions depend on a page while that page
        // loads.
        locations.setEnabled(!loading && locations.getItemCount() > 1);
        categories.setEnabled(!loading && categories.getItemCount() > 1);
        openButton.setEnabled(!loading && reports.getSelectedValue() != null);
        refreshButton.setEnabled(!refreshing);
    }

    private static Optional<String> selectedId(final JComboBox<Choice> box) {
        Choice choice = (Choice) box.getSelectedItem();
        return choice == null ? Optional.empty() : choice.id;
    }

    private static void select(final JComboBox<Choice> box, final Optional<String> id) {
        // Restore the selection by ID. Two locations can have the same label.
        for (int index = 0; index < box.getItemCount(); index++) {
            if (box.getItemAt(index).id.equals(id)) {
                box.setSelectedIndex(index);
                return;
            }
        }
    }

    private static String categoryLabel(final String category) {
        switch (category) {
            case "CONSTRUCTION":
                return "Construction";
            case "ROAD_CLOSED":
                return "Road closure";
            case "HAZARD":
                return "Road hazard";
            default:
                return category;
        }
    }

    private static final class Choice {
        // The ID drives filtering. The label is only what Swing displays.
        private final Optional<String> id;
        private final String label;

        private Choice(final Optional<String> id, final String label) {
            this.id = id;
            this.label = label;
        }

        private static Choice all(final String label) {
            return new Choice(Optional.empty(), label);
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
