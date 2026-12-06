package org.example.citywatch.use_case.bookmark_updates;

import org.example.citywatch.entity.Bookmark;
import org.example.citywatch.entity.FieldChange;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentKey;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.IncidentUpdate;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.ChangeRow;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.Details;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.Outcome;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesOutputData.UpdateRow;
import org.example.citywatch.use_case.gateway.CachedIncident;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.ProfileRepository;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

public class BookmarkUpdatesInteractor implements BookmarkUpdatesInputBoundary {

    private final ProfileRepository profiles;
    private final IncidentCache cache;
    private final BookmarkUpdatesOutputBoundary output;

    public BookmarkUpdatesInteractor(final ProfileRepository profiles,
                                     final IncidentCache cache,
                                     final BookmarkUpdatesOutputBoundary output) {
        this.profiles = Objects.requireNonNull(profiles);
        this.cache = Objects.requireNonNull(cache);
        this.output = Objects.requireNonNull(output);
    }

    //INTERFACE METHODS

    @Override
    public void open(final BookmarkUpdatesInputData input) {
        BookmarkUpdatesOutputData data;
        try {
            IncidentKey key = toKey(input);
            Bookmark bookmark = findBookmark(loadProfile(), key);
            data = buildOutput(Outcome.OPENED, bookmark, cache.find(key));
        } catch (IllegalArgumentException | DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        output.presentUpdates(data);
    }

    @Override
    public void markReviewed(final BookmarkUpdatesInputData input) {
        BookmarkUpdatesOutputData data;
        try {
            IncidentKey key = toKey(input);
            if (input.reviewedUpdateId == null
                    || input.reviewedUpdateId.isBlank()) {
                throw new IllegalArgumentException(
                        "There is no update to mark as reviewed.");
            }
            UserProfile profile = loadProfile();
            Bookmark bookmark = findBookmark(profile, key);
            Optional<CachedIncident> cached = cache.find(key);
            List<IncidentUpdate> history =
                    cached.map(CachedIncident::getUpdates).orElse(List.of());

            int reviewed =
                    indexOf(history, Optional.of(input.reviewedUpdateId));
            if (reviewed < 0) {
                throw new IllegalArgumentException(
                        "That update does not belong to this report.");
            }

            //only move the marker forward, so an older screen cannot make
            // newer updates unread again
            if (reviewed > indexOf(history,
                    bookmark.getLastReviewedUpdateId())) {
                bookmark = bookmark.markAsRead(input.reviewedUpdateId);
                Map<IncidentKey, Bookmark> bookmarks =
                        new HashMap<>(profile.getBookmarks());
                bookmarks.put(key, bookmark);
                profiles.save(profile.withBookmarks(bookmarks));
            }

            data = buildOutput(Outcome.MARKED_REVIEWED, bookmark, cached);
        } catch (IllegalArgumentException | DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        //update the screen only after saving succeeds
        output.presentUpdates(data);
    }

    //HELPERS

    /**
     * Loads the saved profile, or an empty profile if none has been saved yet.
     */
    private UserProfile loadProfile() throws DataAccessException {
        return profiles.load().orElseGet(() -> UserProfile.empty("local"));
    }

    /**
     * COnverts input data to a report key.
     *
     * @throws IllegalArgumentException if the source or record ID is null or
     * blank.
     */
    private static IncidentKey toKey(final BookmarkUpdatesInputData input) {
        if (input == null || input.source == null) {
            throw new IllegalArgumentException("Select a bookmark to open.");
        }
        IncidentSource source;
        try {
            source = IncidentSource.valueOf(input.source);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(
                    "Unknown report source: " + input.source);
        }
        return new IncidentKey(source, input.sourceRecordId);
    }

    /**
     * Returns the bookmark for this report.
     *
     * @throws IllegalArgumentException if the report is not bookmarked.
     */
    private static Bookmark findBookmark(final UserProfile profile, final IncidentKey key) {
        Bookmark bookmark = profile.getBookmarks().get(key);
        if (bookmark == null) {
            throw new IllegalArgumentException(
                    "This report is not bookmarked.");
        }
        return bookmark;
    }

    /**
     * Returns the position of the update with this ID in the history (oldest
     * first),
     * or -1 if the ID is empty or not in history.
     */
    private static int indexOf(final List<IncidentUpdate> history,
                               final Optional<String> updateId) {
        if (updateId.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < history.size(); i++) {
            if (history.get(i).getId().equals(updateId.get())) {
                return i;
            }
        }
        return -1;
    }

    /**
     * Builds the output: latest details, listing state, updates(newest first),
     * with every update after the bookmark's last reviewed update marked as
     * unread.
     */
    private static BookmarkUpdatesOutputData buildOutput(final Outcome outcome,
                                                         final Bookmark bookmark,
                                                         final Optional<CachedIncident> cached) {
        IncidentKey key = bookmark.getIncidentKey();
        List<IncidentUpdate> history =
                cached.map(CachedIncident::getUpdates).orElse(List.of());
        int lastReviewed = indexOf(history, bookmark.getLastReviewedUpdateId());

        List<UpdateRow> rows = new ArrayList<>();
        for (int i = history.size() - 1; i >= 0; i--) {
            IncidentUpdate update = history.get(i);
            rows.add(new UpdateRow(update.getId(), update.getKind().name(),
                    update.getObservedAt(), i > lastReviewed,
                    changeRows(update)));
        }

        Optional<Details> details = cached.map(c -> toDetails(c.getIncident()));
        boolean listed = cached.map(CachedIncident::getListed).orElse(false);
        return new BookmarkUpdatesOutputData(outcome, key.getSource().name(),
                key.getSourceRecordId(), details, listed, rows);
    }

    /**
     * Lists an update's changed fields, sorted by field name so the order is
     * always same.
     */
    private static List<ChangeRow> changeRows(final IncidentUpdate update) {
        List<String> fields =
                new ArrayList<>(update.getChangedFields().keySet());
        fields.sort(null);
        List<ChangeRow> rows = new ArrayList<>();
        for (String field : fields) {
            FieldChange change = update.getChangedFields().get(field);
            rows.add(new ChangeRow(field, change.getPreviousValue(),
                    change.getNewValue()));
        }
        return rows;
    }

    /**
     * Copies the rport fields the bookmarks screen shows into a Details object.
     */
    private static Details toDetails(final Incident incident) {
        return new Details(incident.getTitle(), incident.getDescription(),
                incident.getStreet(), incident.getCategory(),
                incident.getSeverity(), incident.getStatus(),
                incident.getSourceUrl(), incident.getReportedAt());
    }
}
