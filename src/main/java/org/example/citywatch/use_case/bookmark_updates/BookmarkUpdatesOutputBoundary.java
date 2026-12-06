package org.example.citywatch.use_case.bookmark_updates;

public interface BookmarkUpdatesOutputBoundary {
    void presentUpdates(BookmarkUpdatesOutputData data);

    void presentError(String message);
}
