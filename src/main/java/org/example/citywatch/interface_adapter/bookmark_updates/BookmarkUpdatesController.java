package org.example.citywatch.interface_adapter.bookmark_updates;

import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesInputBoundary;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesInputData;

import java.util.Objects;

public class BookmarkUpdatesController {
    private final BookmarkUpdatesInputBoundary interactor;

    public BookmarkUpdatesController(final BookmarkUpdatesInputBoundary interactor) {
        this.interactor = Objects.requireNonNull(interactor);
    }

    public void open(final String source, final String sourceRecordId) {
        interactor.open(new BookmarkUpdatesInputData(source, sourceRecordId));
    }

    /**
     * Marks updates reviewed up to and including updateId, the newest update
     * the view showed.
     */
    public void markReviewed(final String source, final String sourceRecordId,
                             final String updateId) {
        interactor.markReviewed(
                new BookmarkUpdatesInputData(source, sourceRecordId, updateId));
    }
}
