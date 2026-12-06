package org.example.citywatch.interface_adapter.bookmarks;

import org.example.citywatch.use_case.bookmarks.BookmarksInputBoundary;
import org.example.citywatch.use_case.bookmarks.BookmarksInputData;

public final class BookmarksController {
    private final BookmarksInputBoundary interactor;

    public BookmarksController(final BookmarksInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void load() {
        interactor.load();
    }

    public void add(final String source, final String sourceRecordId) {
        interactor.add(new BookmarksInputData(source, sourceRecordId));
    }

    public void remove(final String source, final String sourceRecordId) {
        interactor.remove(new BookmarksInputData(source, sourceRecordId));
    }
}
