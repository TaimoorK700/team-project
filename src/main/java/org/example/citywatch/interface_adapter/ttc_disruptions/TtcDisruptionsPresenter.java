package org.example.citywatch.interface_adapter.ttc_disruptions;

import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsViewModel.AlertItem;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputBoundary;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputData;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputData.AlertRow;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputData.PeriodRow;

import javax.swing.SwingUtilities;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Turns the use case result into text for the TTC Disruptions screen.
 */
public final class TtcDisruptionsPresenter
        implements TtcDisruptionsOutputBoundary {
    static final String NO_DATA_YET =
            "TTC alerts have not been loaded yet. Press Refresh to get them.";
    static final String NO_SUBSCRIPTIONS =
            "You don't follow any TTC routes or stations yet. Add some in the"
                    + " TTC Subscriptions tab.";
    static final String NO_MATCHES =
            "No current alerts for your routes and stations.";
    static final String NO_TIME = "Time not provided";

    private final TtcDisruptionsViewModel viewModel;
    private final DateTimeFormatter timeFormat;

    /**
     * @param viewModel where the formatted result goes
     * @param zone      time zone for showing times (the computer's zone in
     *                  the app)
     */
    public TtcDisruptionsPresenter(final TtcDisruptionsViewModel viewModel,
                                   final ZoneId zone) {
        this.viewModel = Objects.requireNonNull(viewModel);
        // Same format as the refresh status line, so times look the same
        // everywhere
        this.timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a",
                Locale.ENGLISH).withZone(zone);
    }

    @Override
    public void presentDisruptions(final TtcDisruptionsOutputData data) {
        List<AlertItem> matches = toItems(data.matches, false);
        List<AlertItem> advisories = toItems(data.generalAdvisories, true);
        String statusText = data.retrievedAt
                .map(time -> "Last updated: " + timeFormat.format(time))
                .orElse("");
        String emptyText = emptyTextFor(data);
        onEventThread(
                () -> viewModel.showDisruptions(matches, advisories, statusText,
                        emptyText));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    // ---------- helpers ----------

    /**
     * Chooses the message shown when there is nothing to list; "" when there
     * are matches.
     */
    static String emptyTextFor(final TtcDisruptionsOutputData data) {
        if (data.retrievedAt.isEmpty()) {
            return NO_DATA_YET;          // before the first successful refresh
        }
        if (!data.hasSubscriptions) {
            return NO_SUBSCRIPTIONS;     // prompt the user to add subscriptions
        }
        if (data.matches.isEmpty()) {
            return NO_MATCHES;           // loaded fine, nothing affects the
            // user
        }
        return "";
    }

    private List<AlertItem> toItems(final List<AlertRow> rows, final boolean advisory) {
        List<AlertItem> items = new ArrayList<>();
        for (AlertRow row : rows) {
            String title = shortTitle(row.title);
            String affectedText = row.affectedNames.isEmpty()
                    ? "" : "Affects: " + String.join(", ", row.affectedNames);
            String who =
                    advisory ? "General" : String.join(", ", row.affectedNames);
            String label = who + " - " + title;
            items.add(new AlertItem(row.alertId, label, title,
                    row.description.orElse(""),
                    affectedText, timeText(row.periods),
                    row.sourceUrl.orElse("")));
        }
        return items;
    }

    /**
     * The title without the service name (that TTC puts in front), since the
     * label include it.
     * TTC titles look like "Line 1 Yonge-University: ..." (subway) or "88
     * South Leaside – ..." (buses with en dash).
     * When one alert covers several routes, don't list the name: "– Route
     * change ...".
     */
    static String shortTitle(final String title) {
        String text = title.trim();
        int cutIndex = -1;
        for (String separator : new String[] {": ", "– "}) {
            int index = text.indexOf(separator);

            // split the text at the first separator because separator may
            // appear in the later sentence that is not the title.
            if (index >= 0 && (cutIndex < 0 || index < cutIndex)) {
                cutIndex = index;
            }
        }
        if (cutIndex >= 0) {
            text = text.substring(cutIndex + 2).trim();
        }
        return text.isEmpty() ? title : text;
    }

    /**
     * One line per period, e.g. "From 3 Dec 2026, 10:00 AM until 5 Dec 2026,
     * 5:00 AM". Either end may be missing.
     */
    String timeText(final List<PeriodRow> periods) {
        if (periods.isEmpty()) {
            return NO_TIME;
        }
        List<String> lines = new ArrayList<>();
        for (PeriodRow period : periods) {
            if (period.start.isPresent() && period.end.isPresent()) {
                lines.add("From " + format(period.start.get()) + " until "
                        + format(period.end.get()));
            } else if (period.start.isPresent()) {
                lines.add("From " + format(period.start.get())
                        + " until further notice");
            } else if (period.end.isPresent()) {
                lines.add("Until " + format(period.end.get()));
            } else {
                lines.add(NO_TIME);
            }
        }
        return String.join("\n", lines);
    }

    private String format(final Instant time) {
        return timeFormat.format(time);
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
