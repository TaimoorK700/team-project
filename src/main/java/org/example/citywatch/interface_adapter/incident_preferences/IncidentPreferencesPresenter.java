package org.example.citywatch.interface_adapter.incident_preferences;

import org.example.citywatch.use_case.incident_preferences.IncidentPreferencesOutputBoundary;
import org.example.citywatch.use_case.incident_preferences.IncidentPreferencesOutputData;

import javax.swing.SwingUtilities;

public final class IncidentPreferencesPresenter
        implements IncidentPreferencesOutputBoundary {
    private final IncidentPreferencesViewModel viewModel;

    public IncidentPreferencesPresenter(
            final IncidentPreferencesViewModel viewModel) {
        this.viewModel = viewModel;
    }

    @Override
    public void presentPreferences(final IncidentPreferencesOutputData output) {
        IncidentPreferencesViewModel.PreferencesState state =
                new IncidentPreferencesViewModel.PreferencesState(
                        output.categories,
                        output.maximumAge,
                        output.includeUnknownTimes,
                        output.proximityWeight,
                        output.recencyWeight,
                        output.categoryWeight,
                        output.severityWeight,
                        output.saved);
        onEventThread(() -> viewModel.showPreferences(state));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    private static void onEventThread(final Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
