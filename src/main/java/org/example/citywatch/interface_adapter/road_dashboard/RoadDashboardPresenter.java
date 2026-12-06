package org.example.citywatch.interface_adapter.road_dashboard;

import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel.LocationChoice;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel.Page;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel.Row;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputBoundary;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.Period;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardOutputData.RankedRow;

import javax.swing.SwingUtilities;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class RoadDashboardPresenter
        implements RoadDashboardOutputBoundary {
    private final RoadDashboardViewModel viewModel;
    private final DateTimeFormatter timeFormat;

    public RoadDashboardPresenter(final RoadDashboardViewModel viewModel,
                                  final ZoneId zone) {
        this.viewModel = viewModel;
        timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a",
                Locale.ENGLISH).withZone(zone);
    }

    @Override
    public void present(final RoadDashboardOutputData data) {
        List<Row> rows = data.ranked.stream()
                .map(this::toRow)
                .collect(Collectors.toList());

        List<LocationChoice> locations = data.locations.stream()
                .map(location -> new LocationChoice(location.id,
                        location.label))
                .collect(Collectors.toList());

        Page page = new Page(locations, data.categories,
                data.selectedLocationId, data.selectedCategory, rows,
                messageFor(data),
                data.lastRetrievedAt.map(timeFormat::format).orElse(""));
        onEventThread(() -> viewModel.showPage(page));
    }


    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    private Row toRow(final RankedRow result) {
        String street = result.street.filter(value -> !value.isBlank())
                .orElse(result.title);

        List<String> times = new ArrayList<>();
        for (Period period : result.periods) {
            period.start.ifPresent(
                    start -> times.add("Starts " + timeFormat.format(start)));
            period.end.ifPresent(
                    end -> times.add("Ends " + timeFormat.format(end)));
        }
        result.sourceUpdatedAt.ifPresent(
                updated -> times.add("Updated " + timeFormat.format(updated)));
        if (times.isEmpty()) {
            result.reportedAt.ifPresent(reported -> times.add(
                    "Reported " + timeFormat.format(reported)));
        }

        String timing =
                times.isEmpty() ? "Time unavailable" : String.join(", ", times);
        String location = Math.round(result.distanceMetres) + " m from "
                + result.matchedLocationLabel;
        String text = street + "  |  Toronto Road Restrictions  |  " + timing
                + "  |  " + location;
        return new Row(text, result.sourceRecordId);
    }

    private static String messageFor(final RoadDashboardOutputData data) {
        // These cases need distinct messages because the user can take
        // different actions.
        switch (data.state) {
            case NO_SAVED_LOCATIONS:
                return "Add a saved location to see nearby road restrictions.";
            case REPORTS_NOT_LOADED:
                return "Road reports have not loaded yet. Select Refresh to "
                        + "load them.";
            case NO_MATCHES:
                return "No restrictions match these filters.";
            case RESULTS:
                int count = data.ranked.size();
                return count + (count == 1 ? " matching restriction." :
                        " matching restrictions.");
            default:
                throw new IllegalStateException(
                        "Unknown dashboard state " + data.state);
        }
    }

    private static void onEventThread(final Runnable action) {
        // The interactor runs in the background. Swing controls update on
        // the event thread.
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
