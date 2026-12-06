package org.example.citywatch.view.incident_preferences;

import org.example.citywatch.entity.RankingPreset;
import org.example.citywatch.entity.RankingWeights;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesController;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesViewModel;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesViewModel.PreferencesState;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.GridLayout;
import java.time.Duration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ExecutionException;

public final class IncidentPreferencesView extends JPanel {
    private static final Map<String, String> RESTRICTION_TYPES = Map.of(
            "CONSTRUCTION", "Construction",
            "HAZARD", "Hazard",
            "ROAD_CLOSED", "Road closed");
    private final IncidentPreferencesController controller;
    private final IncidentPreferencesViewModel viewModel;

    private final JRadioButton allRestrictionTypes =
            new JRadioButton("All restriction types");
    private final JRadioButton specificRestrictionTypes =
            new JRadioButton("Specific restriction types");
    private final JPanel categoryChoices =
            new JPanel(new GridLayout(0, 2, 8, 0));
    private final Map<String, JCheckBox> categoryBoxes = new LinkedHashMap<>();
    private final JComboBox<AgeOption> ageChoices = new JComboBox<>();
    private final JCheckBox includeUnknownTimes = new JCheckBox("Include");

    private final JComboBox<RankingOption> rankingChoices = new JComboBox<>();
    private final JTextArea rankingDescription = new JTextArea(2, 28);

    private final JButton saveButton = new JButton("Save preferences");
    private final JButton reloadButton = new JButton("Reload");
    private final JButton restoreDefaultsButton =
            new JButton("Restore defaults");
    private final JTextArea statusArea = new JTextArea(3, 40);

    private boolean loaded;
    private boolean busy;

    public IncidentPreferencesView(
            final IncidentPreferencesController controller,
            final IncidentPreferencesViewModel viewModel) {
        super(new BorderLayout(12, 12));
        this.controller = controller;
        this.viewModel = viewModel;

        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        ageChoices.addItem(new AgeOption("Any time", Optional.empty()));
        ageChoices.addItem(new AgeOption(
                "Last 24 hours", Optional.of(Duration.ofHours(24))));
        ageChoices.addItem(new AgeOption(
                "Last 72 hours", Optional.of(Duration.ofHours(72))));
        ageChoices.addItem(new AgeOption(
                "Last 7 days", Optional.of(Duration.ofDays(7))));

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.add(new JLabel("Report recency"));
        form.add(ageChoices);
        form.add(new JLabel("Reports with unknown timestamps"));
        form.add(includeUnknownTimes);

        rankingDescription.setEditable(false);
        rankingDescription.setFocusable(false);
        rankingDescription.setOpaque(false);
        rankingDescription.setLineWrap(true);
        rankingDescription.setWrapStyleWord(true);
        rankingDescription.setFont(ageChoices.getFont());

        form.add(new JLabel("Ranking preference"));
        form.add(rankingChoices);
        form.add(new JLabel(" "));
        form.add(rankingDescription);

        rankingChoices.addActionListener(event -> updateRankingDescription());

        JPanel settings = new JPanel(new BorderLayout(0, 8));
        settings.add(createRestrictionTypePanel(), BorderLayout.NORTH);
        settings.add(form, BorderLayout.CENTER);

        JPanel formContainer = new JPanel(new BorderLayout());
        formContainer.add(settings, BorderLayout.NORTH);
        add(new JScrollPane(formContainer), BorderLayout.CENTER);

        JPanel buttons = new JPanel();
        buttons.add(saveButton);
        buttons.add(reloadButton);
        buttons.add(restoreDefaultsButton);

        statusArea.setEditable(false);
        statusArea.setFocusable(false);
        statusArea.setOpaque(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);

        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(statusArea, BorderLayout.CENTER);
        add(bottom, BorderLayout.SOUTH);

        saveButton.addActionListener(event -> savePreferences());
        reloadButton.addActionListener(event -> loadPreferences());
        restoreDefaultsButton.addActionListener(
                event -> controller.previewDefaults());

        viewModel.addPropertyChangeListener(event -> {
            if ("preferences".equals(event.getPropertyName())) {
                populate(viewModel.getPreferences());
            } else if ("error".equals(event.getPropertyName())) {
                statusArea.setForeground(new Color(160, 0, 0));
                statusArea.setText(viewModel.getError());
            }
        });

        updateControls();
    }

    private JPanel createRestrictionTypePanel() {
        ButtonGroup modes = new ButtonGroup();
        modes.add(allRestrictionTypes);
        modes.add(specificRestrictionTypes);

        allRestrictionTypes.addActionListener(event -> updateControls());
        specificRestrictionTypes.addActionListener(event -> updateControls());

        JPanel modeChoices = new JPanel(new GridLayout(0, 1));
        modeChoices.add(allRestrictionTypes);
        modeChoices.add(specificRestrictionTypes);

        JPanel panel = new JPanel(new BorderLayout(0, 4));
        panel.setBorder(BorderFactory.createTitledBorder("Restriction types"));
        panel.add(modeChoices, BorderLayout.NORTH);
        panel.add(categoryChoices, BorderLayout.CENTER);
        return panel;
    }

    private void populateCategoryChoices(final Set<String> savedCategories) {
        Set<String> identifiers = new TreeSet<>(RESTRICTION_TYPES.keySet());
        identifiers.addAll(savedCategories);

        categoryBoxes.clear();
        categoryChoices.removeAll();

        for (String identifier : identifiers) {
            String label = RESTRICTION_TYPES.getOrDefault(
                    identifier, "Previously saved type (" + identifier + ")");
            JCheckBox box =
                    new JCheckBox(label, savedCategories.contains(identifier));
            categoryBoxes.put(identifier, box);
            categoryChoices.add(box);
        }

        JRadioButton selectedMode = savedCategories.isEmpty()
                ? allRestrictionTypes
                : specificRestrictionTypes;
        selectedMode.setSelected(true);

        categoryChoices.revalidate();
        categoryChoices.repaint();
    }

    private Set<String> selectedCategoryIds() {
        Set<String> selected = new HashSet<>();
        categoryBoxes.forEach((identifier, box) -> {
            if (box.isSelected()) {
                selected.add(identifier);
            }
        });
        return Set.copyOf(selected);
    }

    public void loadPreferences() {
        runAsync(controller::load);
    }

    private void savePreferences() {
        // Capture Swing values on the EDT before starting background work.
        Optional<Set<String>> categories = allRestrictionTypes.isSelected()
                ? Optional.empty()
                : Optional.of(selectedCategoryIds());
        AgeOption age = (AgeOption) ageChoices.getSelectedItem();
        boolean unknownTimes = includeUnknownTimes.isSelected();
        RankingOption ranking =
                (RankingOption) rankingChoices.getSelectedItem();

        if (age == null || ranking == null) {
            return;
        }

        RankingWeights weights = ranking.weights;
        runAsync(() -> controller.save(
                categories,
                age.maximumAge,
                unknownTimes,
                Double.toString(weights.getProximity()),
                Double.toString(weights.getRecency()),
                Double.toString(weights.getCategory()),
                Double.toString(weights.getSeverity())));
    }

    private void populate(final PreferencesState data) {
        populateCategoryChoices(data.categories);
        selectAge(data.maximumAge);
        includeUnknownTimes.setSelected(data.includeUnknownTimes);

        selectRanking(new RankingWeights(
                data.proximityWeight,
                data.recencyWeight,
                data.categoryWeight,
                data.severityWeight));

        loaded = true;
        statusArea.setForeground(new Color(0, 110, 0));
        statusArea.setText(data.saved ? "Preferences saved." : "");
        updateControls();
    }

    private void selectRanking(final RankingWeights savedWeights) {
        rankingChoices.removeAllItems();

        RankingOption selected = null;

        for (RankingPreset preset : RankingPreset.values()) {
            RankingOption option = new RankingOption(
                    preset.getLabel(),
                    preset.getDescription(),
                    preset.getWeights());

            rankingChoices.addItem(option);

            if (selected == null && preset.matches(savedWeights)) {
                selected = option;
            }
        }

        if (selected == null) {
            selected = new RankingOption(
                    "Custom",
                    "Keep your previously saved custom ranking settings.",
                    savedWeights);

            rankingChoices.addItem(selected);
        }

        rankingChoices.setSelectedItem(selected);
        updateRankingDescription();
    }

    private void updateRankingDescription() {
        RankingOption selected =
                (RankingOption) rankingChoices.getSelectedItem();
        rankingDescription.setText(
                selected == null ? "" : selected.description);
    }

    private void selectAge(final Optional<Duration> maximumAge) {
        for (int i = 0; i < ageChoices.getItemCount(); i++) {
            if (ageChoices.getItemAt(i).maximumAge.equals(maximumAge)) {
                ageChoices.setSelectedIndex(i);
                return;
            }
        }

        AgeOption custom = new AgeOption(
                "Saved custom time limit", maximumAge);
        ageChoices.addItem(custom);
        ageChoices.setSelectedItem(custom);
    }

    private void updateControls() {
        boolean editable = loaded && !busy;

        allRestrictionTypes.setEnabled(editable);
        specificRestrictionTypes.setEnabled(editable);

        boolean categoriesEditable =
                editable && specificRestrictionTypes.isSelected();
        categoryBoxes.values()
                .forEach(box -> box.setEnabled(categoriesEditable));

        ageChoices.setEnabled(editable);
        includeUnknownTimes.setEnabled(editable);
        rankingChoices.setEnabled(editable);

        saveButton.setEnabled(editable);
        restoreDefaultsButton.setEnabled(editable);
        reloadButton.setEnabled(!busy);
    }

    private void runAsync(final Runnable action) {
        if (busy) {
            return;
        }

        busy = true;
        statusArea.setForeground(Color.DARK_GRAY);
        statusArea.setText("Working...");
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
                    viewModel.showError(
                            "Operation interrupted. Please retry.");
                } catch (ExecutionException exception) {
                    viewModel.showError(
                            "Unexpected failure. Reload and retry: "
                                    + exception.getCause().getMessage());
                } finally {
                    busy = false;
                    updateControls();
                }
            }
        }.execute();
    }

    private static final class RankingOption {
        private final String label;
        private final String description;
        private final RankingWeights weights;

        private RankingOption(
                final String label,
                final String description,
                final RankingWeights weights) {
            this.label = label;
            this.description = description;
            this.weights = weights;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private static final class AgeOption {
        private final String label;
        private final Optional<Duration> maximumAge;

        private AgeOption(final String label, final Optional<Duration> maximumAge) {
            this.label = label;
            this.maximumAge = maximumAge;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
