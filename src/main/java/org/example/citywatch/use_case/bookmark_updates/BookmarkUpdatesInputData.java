package org.example.citywatch.use_case.bookmark_updates;

public class BookmarkUpdatesInputData {
    public final String source;
    public final String sourceRecordId;
    public final String reviewedUpdateId;

    public BookmarkUpdatesInputData(String source, String sourceRecordId) {
        this(source, sourceRecordId, null);
    }

    public BookmarkUpdatesInputData(String source, String sourceRecordId,
                                    String reviewUpdateId) {
        this.source = source;
        this.sourceRecordId = sourceRecordId;
        this.reviewedUpdateId = reviewUpdateId;
    }
}
