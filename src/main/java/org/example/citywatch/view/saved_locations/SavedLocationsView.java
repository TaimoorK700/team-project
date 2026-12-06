package org.example.citywatch.view.saved_locations;

import org.example.citywatch.interface_adapter.saved_locations.SavedLocationsController;
import org.example.citywatch.interface_adapter.saved_locations.SavedLocationsViewModel;
import org.example.citywatch.use_case.gateway.AddressGeocoder.Match;
import org.example.citywatch.use_case.saved_locations.SavedLocationsOutputData.LocationData;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

public final class SavedLocationsView extends JPanel {
    private static final CoveragePreset DEFAULT_COVERAGE =
            CoveragePreset.NEIGHBORHOOD;
    private final SavedLocationsController controller;
    private final SavedLocationsViewModel viewModel;

    private final DefaultListModel<LocationData> listModel =
            new DefaultListModel<>();
    private final JList<LocationData> locations = new JList<>(listModel);

    private final JTextField labelField = new JTextField(18);

    private final JTextField addressField = new JTextField(18);
    private final JComboBox<CoveragePreset> coverageDropdown =
            new JComboBox<>(CoveragePreset.values());


    private final JButton addButton = new JButton("Add");
    private final JButton editButton = new JButton("Save changes");
    private final JButton deleteButton = new JButton("Delete");
    private final JButton clearButton = new JButton("Clear form");
    private final JButton reloadButton = new JButton("Reload");

    private final JTextArea errorArea = new JTextArea(3, 40);
    private boolean busy;

    public SavedLocationsView(final SavedLocationsController controller,
                              final SavedLocationsViewModel viewModel) {
        super(new BorderLayout(12, 12));
        this.controller = controller;
        this.viewModel = viewModel;

        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        setPreferredSize(new Dimension(850, 420));
        add(new JLabel("Saved locations — select a location to edit or delete"),
                BorderLayout.NORTH);

        locations.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        DefaultListCellRenderer renderer = new DefaultListCellRenderer();

        locations.setCellRenderer((list, value, index, selected, focused) -> {
            JLabel label = (JLabel) renderer.getListCellRendererComponent(
                    list, value, index, selected, focused);
            label.putClientProperty("html.disable", Boolean.TRUE);
            String address = value.address.isBlank() ? "Address unavailable" :
                    value.address;
            CoveragePreset coverage =
                    CoveragePreset.fromRadius(value.radiusMetres);
            String coverageLabel =
                    coverage == null ? "Custom coverage" : coverage.label;

            label.setText(
                    value.label + " | " + address + " | " + coverageLabel);
            return label;
        });

        JPanel form = new JPanel(new GridLayout(3, 2, 8, 8));
        form.add(new JLabel("Label"));
        form.add(labelField);
        form.add(new JLabel("Street address"));
        form.add(addressField);
        form.add(new JLabel("Coverage"));
        coverageDropdown.setSelectedItem(DEFAULT_COVERAGE);
        form.add(coverageDropdown);

        JPanel formContainer = new JPanel(new BorderLayout());
        formContainer.add(form, BorderLayout.NORTH);

        JSplitPane split = new JSplitPane(
                JSplitPane.HORIZONTAL_SPLIT,
                new JScrollPane(locations), formContainer);
        split.setResizeWeight(0.55);
        add(split, BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.add(addButton);
        buttons.add(editButton);
        buttons.add(deleteButton);
        buttons.add(clearButton);
        buttons.add(reloadButton);

        errorArea.setEditable(false);
        errorArea.setFocusable(false);
        errorArea.setOpaque(false);
        errorArea.setLineWrap(true);
        errorArea.setWrapStyleWord(true);
        errorArea.setForeground(new Color(160, 0, 0));

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(errorArea, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        locations.addListSelectionListener(event -> {
            if (!event.getValueIsAdjusting()) {
                LocationData selected = locations.getSelectedValue();
                if (selected != null) {
                    labelField.setText(selected.label);
                    addressField.setText(selected.address);
                    coverageDropdown.setSelectedItem(
                            CoveragePreset.fromRadius(selected.radiusMetres));
                }
                updateControls();
            }
        });

        addButton.addActionListener(event -> save(false));
        editButton.addActionListener(event -> save(true));
        deleteButton.addActionListener(event -> {
            LocationData selected = locations.getSelectedValue();
            if (selected != null) {
                runAsync(() -> controller.delete(selected.id));
            }
        });
        clearButton.addActionListener(event -> clearForm());
        reloadButton.addActionListener(event -> loadLocations());

        viewModel.addPropertyChangeListener(event -> {
            if ("locations".equals(event.getPropertyName())) {
                listModel.clear();
                for (LocationData location : viewModel.getLocations()) {
                    listModel.addElement(location);
                }
                clearForm();
            }

            // Errors leave the form intact so the user can correct or retry it.
            errorArea.setText(viewModel.getError());
        });

        updateControls();
    }

    public void loadLocations() {
        runAsync(controller::load);
    }

    private void save(final boolean editing) {
        LocationData selected = locations.getSelectedValue();
        if (editing && selected == null) {
            return;
        }

        String label = labelField.getText();
        String address = addressField.getText();
        CoveragePreset coverage =
                (CoveragePreset) coverageDropdown.getSelectedItem();
        double radiusMetres =
                editing ? selected.radiusMetres : DEFAULT_COVERAGE.radiusMetres;
        if (coverage != null) {
            radiusMetres = coverage.radiusMetres;
        }
        String radius = Double.toString(radiusMetres);
        Consumer<Match> submit = match -> {
            if (editing) {
                controller.edit(selected.id, label, address, radius, match);
            } else {
                controller.add(label, address, radius, match);
            }
        };

        runAsync(() -> submit.accept(null), () -> chooseAddress(submit));
    }

    private void chooseAddress(final Consumer<Match> submit) {
        List<Match> choices = viewModel.takeAddressChoices();
        if (choices.isEmpty()) {
            return;
        }

        Match selected = (Match) JOptionPane.showInputDialog(
                this, "Select the address to save.", "Choose an address",
                JOptionPane.QUESTION_MESSAGE, null, choices.toArray(),
                choices.get(0));

        if (selected != null) {
            runAsync(() -> submit.accept(selected));
        }
    }

    private void clearForm() {
        locations.clearSelection();
        labelField.setText("");
        addressField.setText("");
        coverageDropdown.setSelectedItem(DEFAULT_COVERAGE);
        updateControls();
    }

    private void updateControls() {
        boolean selected = locations.getSelectedValue() != null;
        locations.setEnabled(!busy);
        labelField.setEnabled(!busy);
        addressField.setEnabled(!busy);
        coverageDropdown.setEnabled(!busy);
        addButton.setEnabled(!busy);
        editButton.setEnabled(!busy && selected);
        deleteButton.setEnabled(!busy && selected);
        clearButton.setEnabled(!busy);
        reloadButton.setEnabled(!busy);
    }

    private void runAsync(final Runnable action) {
        runAsync(action, () -> {
        });
    }

    private void runAsync(final Runnable action, final Runnable afterSuccess) {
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
                    return;
                } catch (ExecutionException exception) {
                    viewModel.showError("Unexpected failure. Reload and retry: "
                            + exception.getCause().getMessage());
                    return;
                } finally {
                    busy = false;
                    updateControls();
                }
                afterSuccess.run();
            }
        }.execute();
    }

    private enum CoveragePreset {
        IMMEDIATE_AREA("Immediate area", "500 m", 500),
        NEIGHBORHOOD("Neighborhood", "1 km", 1000),
        WIDER_AREA("Wider area", "3 km", 3000);

        private final String label;
        private final String distanceLabel;
        private final double radiusMetres;

        CoveragePreset(final String label, final String distanceLabel,
                       final double radiusMetres) {
            this.label = label;
            this.distanceLabel = distanceLabel;
            this.radiusMetres = radiusMetres;
        }

        private static CoveragePreset fromRadius(final double radiusMetres) {
            for (CoveragePreset preset : values()) {
                if (preset.radiusMetres == radiusMetres) {
                    return preset;
                }
            }
            return null;
        }

        @Override
        public String toString() {
            return label + " (" + distanceLabel + ") ";
        }
    }
}
