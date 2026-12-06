package org.example.citywatch.use_case.bookmarks;

import java.time.Instant;
import java.util.List;
import java.util.Objects;

public final class BookmarksOutputData {
    public enum Outcome {
        LOADED,
        ADDED,
        ALREADY_BOOKMARKED,
        REMOVED
    }

    public final Outcome outcome;
    public final List<SavedReportRow> bookmarks;

    /**
     * BookmarksOutputData constructor
     *
     * @param outcome   outcome of use case, can be one of: LOADED, ADDED,
     *                  ALREADY_BOOKMARKED, REMOVED
     * @param bookmarks rows already sorted into display order by the interactor
     */
    public BookmarksOutputData(Outcome outcome,
                               List<SavedReportRow> bookmarks) {
        this.outcome = Objects.requireNonNull(outcome);
        this.bookmarks = List.copyOf(bookmarks);
    }

    public static final class SavedReportRow {
        public final String source;
        public final String sourceRecordId;
        public final Instant savedAt;
        public final boolean detailsAvailable;
        public final String title;  //title == "" when details are unavailable
        public final boolean listed;    //only used when detailsAvailable

        public SavedReportRow(String source, String sourceRecordId,
                              Instant savedAt,
                              boolean detailsAvailable, String title,
                              boolean listed) {
            this.source = Objects.requireNonNull(source);
            this.sourceRecordId = Objects.requireNonNull(sourceRecordId);
            this.savedAt = Objects.requireNonNull(savedAt);
            this.detailsAvailable = detailsAvailable;
            this.title = Objects.requireNonNull(title);
            this.listed = listed;
        }
    }
}
