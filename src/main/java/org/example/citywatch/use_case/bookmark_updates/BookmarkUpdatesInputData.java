package org.example.citywatch.use_case.bookmark_updates;

public class BookmarkUpdatesInputData {
    public final String source;
    public final String sourceRecordId;
    public final String reviewedUpdateId;

    public BookmarkUpdatesInputData(final String source, final String sourceRecordId) {
        this(source, sourceRecordId, null);
    }

    public BookmarkUpdatesInputData(final String source, final String sourceRecordId,
                                    final String reviewUpdateId) {
        this.source = source;
        this.sourceRecordId = sourceRecordId;
        this.reviewedUpdateId = reviewUpdateId;
    }
}
