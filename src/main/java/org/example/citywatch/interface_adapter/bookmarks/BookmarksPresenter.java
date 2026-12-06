package org.example.citywatch.interface_adapter.bookmarks;

import org.example.citywatch.interface_adapter.bookmarks.BookmarksViewModel.SavedReportItem;
import org.example.citywatch.use_case.bookmarks.BookmarksOutputBoundary;
import org.example.citywatch.use_case.bookmarks.BookmarksOutputData;
import org.example.citywatch.use_case.bookmarks.BookmarksOutputData.SavedReportRow;

import javax.swing.SwingUtilities;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class BookmarksPresenter implements BookmarksOutputBoundary {
    static final String DETAILS_UNAVAILABLE = "Details unavailable";
    static final String NO_LONGER_LISTED = "No longer listed by source";

    private final BookmarksViewModel viewModel;
    private final DateTimeFormatter savedAtFormat;

    /**
     * @param viewModel the view model to update
     * @param zone      the time zone used to show saved timestamps
     */
    public BookmarksPresenter(final BookmarksViewModel viewModel, final ZoneId zone) {
        this.viewModel = Objects.requireNonNull(viewModel);
        this.savedAtFormat = DateTimeFormatter.ofPattern(
                        "d MMM yyyy, h:mm a", Locale.ENGLISH)
                .withZone(zone);
    }

    @Override
    public void presentBookmarks(final BookmarksOutputData data) {
        List<SavedReportItem> items = new ArrayList<>();
        for (SavedReportRow row : data.bookmarks) {
            items.add(toItem(row));
        }
        String message = messageFor(data.outcome);
        onEventThread(() -> viewModel.showBookmarks(items, message));
    }

    @Override
    public void presentError(final String message) {
        onEventThread(() -> viewModel.showError(message));
    }

    /*
    HELPERS
     */

    /**
     * Formats one bookmark row to display.
     */
    private SavedReportItem toItem(final SavedReportRow row) {
        String title;
        String status;

        if (!row.detailsAvailable) {
            title = sourceName(row.source) + " report " + row.sourceRecordId;
            status = DETAILS_UNAVAILABLE;
        } else {
            title = row.title;
            status = row.listed ? "" : NO_LONGER_LISTED;
        }

        String savedAt = "Saved " + savedAtFormat.format(row.savedAt);
        return new SavedReportItem(row.source, row.sourceRecordId, title,
                savedAt, status);
    }

    /**
     * Chooses the status message shown after an action.
     */
    private static String messageFor(final BookmarksOutputData.Outcome outcome) {
        switch (outcome) {
            case ADDED:
                return "Bookmark added.";
            case ALREADY_BOOKMARKED:
                return "This report is already bookmarked.";
            case REMOVED:
                return "Bookmark removed.";
            case LOADED:
            default:
                return "";
        }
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
                return "Road restriction";
        }
    }

    /**
     * Runs the update on the Swing thread. If not on EDT, queues the action.
     */
    private static void onEventThread(final Runnable action) {
        if (SwingUtilities.isEventDispatchThread()) {
            action.run();
        } else {
            SwingUtilities.invokeLater(action);
        }
    }
}
