package org.example.citywatch.interface_adapter.road_restriction_details;

import org.example.citywatch.entity.EffectivePeriod;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsOutputBoundary;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsOutputData;

import javax.swing.SwingUtilities;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Optional;

public final class RoadRestrictionDetailsPresenter
        implements RoadRestrictionDetailsOutputBoundary {
    private final RoadRestrictionDetailsViewModel viewModel;
    private final DateTimeFormatter timeFormat;

    public RoadRestrictionDetailsPresenter(
            final RoadRestrictionDetailsViewModel viewModel, final ZoneId zone) {
        this.viewModel = viewModel;
        timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a",
                Locale.ENGLISH).withZone(zone);
    }

    @Override
    public void presentDetails(final RoadRestrictionDetailsOutputData data) {
        Incident report = data.report;

        // Show the report and the same matched location and distance as the
        // dashboard.
        StringBuilder text = new StringBuilder()
                .append(report.getTitle()).append("\n\n")
                .append("Street: ")
                .append(report.getStreet().filter(value -> !value.isBlank())
                        .orElse("Unavailable")).append('\n')
                .append("Source: City of Toronto Road Restrictions\n")
                .append("Report ID: ")
                .append(report.getKey().getSourceRecordId()).append('\n')
                .append("Matched location: ")
                .append(Math.round(data.distanceMetres))
                .append(" m from ").append(data.matchedLocation.getLabel())
                .append('\n');

        if (!data.listed) {
            text.append(
                    "Status: No longer listed by source. Showing last-known "
                            + "details.\n");
        }

        // Display each reported period and label any missing start, end, or
        // update time.
        if (report.getEffectivePeriods().isEmpty()) {
            text.append("Start: Unavailable\nEnd: Unavailable\n");
        }
        for (EffectivePeriod period : report.getEffectivePeriods()) {
            text.append("Start: ").append(formatTime(period.getStart()))
                    .append('\n');
            text.append("End: ").append(formatTime(period.getEnd()))
                    .append('\n');
        }
        text.append("Updated: ").append(formatTime(report.getSourceUpdatedAt()))
                .append("\n\n")
                .append("Description\n")
                .append(report.getDescription()
                        .filter(value -> !value.isBlank())
                        .orElse("Unavailable"));

        String details = text.toString();
        onEventThread(() -> viewModel.showDetails(details, data.bookmarked));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    private String formatTime(final Optional<Instant> time) {
        return time.map(timeFormat::format).orElse("Unavailable");
    }

    private static void onEventThread(final Runnable action) {
        // File access runs in the background. Swing receives updates on its
        // event thread.
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
