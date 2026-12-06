package org.example.citywatch.use_case.bookmark_updates;

public interface BookmarkUpdatesInputBoundary {
    void open(BookmarkUpdatesInputData input);

    void markReviewed(BookmarkUpdatesInputData input);
}
