package org.example.citywatch.use_case.bookmarks;

public final class BookmarksInputData {
    public final String source;
    public final String sourceRecordId;

    public BookmarksInputData(final String source, final String sourceRecordId) {
        this.source = source;
        this.sourceRecordId = sourceRecordId;
    }
}
