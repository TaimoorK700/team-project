package org.example.citywatch.interface_adapter.refresh_reports;

import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsViewModel.SourceStatus;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputBoundary;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputData;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputData.Outcome;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsOutputData.SourceResult;

import javax.swing.SwingUtilities;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public class RefreshReportsPresenter implements RefreshReportsOutputBoundary {
    static final String ALL_REFRESHED = "Reports refreshed.";
    static final String SOME_FAILED = "Some reports could not be refreshed.";
    static final String ALL_FAILED = "Reports could not be refreshed.";

    private final RefreshReportsViewModel viewModel;
    private final DateTimeFormatter timeFormat;

    public RefreshReportsPresenter(final RefreshReportsViewModel viewModel,
                                   final ZoneId zone) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a",
                Locale.ENGLISH).withZone(zone);
    }

    @Override
    public void presentRefresh(final RefreshReportsOutputData data) {
        List<SourceStatus> statuses = new ArrayList<>();
        int refreshed = 0;
        for (SourceResult result : data.results) {
            statuses.add(toStatus(result));
            if (result.outcome == Outcome.REFRESHED) {
                refreshed++;
            }
        }
        String summary = summaryFor(refreshed, data.results.size());
        onEventThread(() -> viewModel.showRefresh(statuses, summary));
    }

    //HELPERS

    /**
     * Formats one source's result as a status line.
     */
    private SourceStatus toStatus(final SourceResult result) {
        String name = sourceName(result.source);
        String time = result.lastSuccessfulRetrieval.map(timeFormat::format)
                .orElse("");
        boolean refreshed = result.outcome == Outcome.REFRESHED;

        String text;
        if (refreshed) {
            text = name + ": updated " + time + changesText(
                    result.updatesRecorded);
        } else {
            String reason = result.message.orElse("no details given");
            String data = time.isEmpty() ? "No data yet." :
                    "Showing data from " + time + ".";
            text = name + ": could not refresh (" + reason + "). " + data;
        }
        return new SourceStatus(result.source, refreshed, text, time);
    }

    /**
     * Chooses the summary line from how many sources refreshed.
     */
    private static String summaryFor(final int refreshed, final int total) {
        if (refreshed == total) {
            return ALL_REFRESHED;
        }
        if (refreshed == 0) {
            return ALL_FAILED;
        }
        return SOME_FAILED;
    }

    /**
     * Describes how many updates were recorded, or "" for none.
     */
    private static String changesText(final int updates) {
        if (updates == 0) {
            return "";
        }
        return updates == 1 ? " (1 change)" : " (" + updates + " changes)";
    }

    /**
     * Names a report source.
     */
    private static String sourceName(final String source) {
        switch (source) {
            case "TTC":
                return "TTC";
            case "TORONTO_ROAD":
            default:
                return "Road restrictions";
        }
    }

    /**
     * Runs the update on the Swing thread. If not on the EDT, queues the
     * action.
     */
    private static void onEventThread(final Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
