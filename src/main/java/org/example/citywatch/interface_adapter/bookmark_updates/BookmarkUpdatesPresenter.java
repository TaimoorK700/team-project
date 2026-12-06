package org.example.citywatch.interface_adapter.bookmark_updates;

import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel.Report;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel.UpdateItem;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputBoundary;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.ChangeRow;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.Details;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.UpdateRow;

import javax.swing.SwingUtilities;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

public final class BookmarkUpdatesPresenter
        implements BookmarkUpdatesOutputBoundary {
    static final String NO_LONGER_LISTED = "No longer listed by source";
    static final String DETAILS_UNAVAILABLE = "Details unavailable";
    static final String NO_UPDATES = "No recorded updates yet.";
    static final String NO_UNREAD = "No unread updates.";
    static final String MARKED_REVIEWED = "Marked as reviewed.";
    static final String NO_VALUE = "(none)";

    private final BookmarkUpdatesViewModel viewModel;
    private final DateTimeFormatter timeFormat;

    /**
     * @param viewModel the view model to update
     * @param zone      the time zone used to show times
     */
    public BookmarkUpdatesPresenter(final BookmarkUpdatesViewModel viewModel,
                                    final ZoneId zone) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.timeFormat = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a",
                        Locale.ENGLISH)
                .withZone(zone);
    }

    @Override
    public void presentUpdates(final BookmarkUpdatesOutputData data) {
        List<UpdateItem> items = new ArrayList<>();
        for (UpdateRow row : data.updates) {
            items.add(toItem(row));
        }

        String title = data.details.map(d -> d.title)
                .orElse(sourceName(data.source) + " report "
                        + data.sourceRecordId);
        String message = data.outcome
                == BookmarkUpdatesOutputData.Outcome.MARKED_REVIEWED
                ? MARKED_REVIEWED : "";

        Report report = new Report(data.source, data.sourceRecordId, title,
                listingText(data), detailLines(data.details), summaryText(data),
                message, items, data.unreadCount > 0);
        onEventThread(() -> viewModel.showReport(report));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    //HELPERS

    private UpdateItem toItem(final UpdateRow row) {
        List<String> lines = new ArrayList<>();
        for (ChangeRow change : row.changes) {
            lines.add(fieldLabel(change.field) + ": "
                    + change.previousValue.orElse(NO_VALUE) + " → "
                    + change.newValue.orElse(NO_VALUE));
        }
        return new UpdateItem(row.id, kindText(row.kind),
                timeFormat.format(row.observedAt),
                row.unread, lines);
    }

    /**
     * Labels a report the cache does not know, or one its source no longer
     * lists.
     */
    private static String listingText(final BookmarkUpdatesOutputData data) {
        if (data.details.isEmpty()) {
            return DETAILS_UNAVAILABLE;
        }
        return data.listed ? "" : NO_LONGER_LISTED;
    }

    /**
     * One line per detail the source supplied; missing details are left out.
     */
    private List<String> detailLines(final Optional<Details> details) {
        List<String> lines = new ArrayList<>();
        if (details.isEmpty()) {
            return lines;
        }
        Details d = details.get();
        d.description.ifPresent(v -> lines.add("Description: " + v));
        d.street.ifPresent(v -> lines.add("Street: " + v));
        d.category.ifPresent(v -> lines.add("Category: " + v));
        d.severity.ifPresent(v -> lines.add("Severity: " + v));
        d.status.ifPresent(v -> lines.add("Status: " + v));
        d.reportedAt.ifPresent(
                v -> lines.add("Reported: " + timeFormat.format(v)));
        d.sourceUrl.ifPresent(v -> lines.add("Source link: " + v));
        return lines;
    }

    private static String summaryText(final BookmarkUpdatesOutputData data) {
        if (data.updates.isEmpty()) {
            return NO_UPDATES;
        }
        if (data.unreadCount == 0) {
            return NO_UNREAD;
        }
        return data.unreadCount == 1 ? "1 unread update." :
                data.unreadCount + " unread updates.";
    }

    private static String kindText(final String kind) {
        switch (kind) {
            case "NEWLY_OBSERVED":
                return "First observed";
            case "CHANGED":
                return "Changed";
            case "NO_LONGER_LISTED":
                return NO_LONGER_LISTED;
            case "RELISTED":
            default:
                return "Listed again";
        }
    }

    /**
     * Turns the change detector's field names into readable labels.
     */
    private static String fieldLabel(final String field) {
        switch (field) {
            case "title":
                return "Title";
            case "description":
                return "Description";
            case "sourceUrl":
                return "Source link";
            case "category":
                return "Category";
            case "street":
                return "Street";
            case "coordinates":
                return "Location";
            case "severity":
                return "Severity";
            case "status":
                return "Status";
            case "reportedAt":
                return "Reported";
            case "effectivePeriods":
                return "Effective period";
            case "transitScopes":
                return "Affected service";
            default:
                return field;
        }
    }

    private static String sourceName(final String source) {
        switch (source) {
            case "TTC":
                return "TTC";
            case "TORONTO_ROAD":
            default:
                return "Road restriction";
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
