package org.example.citywatch.use_case.bookmark_updates;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class BookmarkUpdatesOutputData {
    public enum Outcome { OPENED, MARKED_REVIEWED }

    public final Outcome outcome;
    public final String source;
    public final String sourceRecordId;
    public final Optional<Details> details;
    //false when the report is missing from its source's latest complete
    // snapshot
    public final boolean listed;
    public final List<UpdateRow> updates;
    public final int unreadCount;

    public BookmarkUpdatesOutputData(final Outcome outcome, final String source,
                                     final String sourceRecordId,
                                     final Optional<Details> details,
                                     final boolean listed, final List<UpdateRow> updates) {
        this.outcome = Objects.requireNonNull(outcome);
        this.source = Objects.requireNonNull(source);
        this.sourceRecordId = Objects.requireNonNull(sourceRecordId);
        this.details = Objects.requireNonNull(details);
        this.listed = listed;
        this.updates = List.copyOf(updates);
        this.unreadCount =
                (int) this.updates.stream().filter(u -> u.unread).count();

    }

    /**
     * The report's latest stored details.
     */
    public static final class Details {
        public final String title;
        public final Optional<String> description;
        public final Optional<String> street;
        public final Optional<String> category;
        public final Optional<String> severity;
        public final Optional<String> status;
        public final Optional<String> sourceUrl;
        public final Optional<Instant> reportedAt;

        public Details(final String title, final Optional<String> description,
                       final Optional<String> street,
                       final Optional<String> category, final Optional<String> severity,
                       final Optional<String> status,
                       final Optional<String> sourceUrl,
                       final Optional<Instant> reportedAt) {
            this.title = Objects.requireNonNull(title);
            this.description = Objects.requireNonNull(description);
            this.street = Objects.requireNonNull(street);
            this.category = Objects.requireNonNull(category);
            this.severity = Objects.requireNonNull(severity);
            this.status = Objects.requireNonNull(status);
            this.sourceUrl = Objects.requireNonNull(sourceUrl);
            this.reportedAt = Objects.requireNonNull(reportedAt);
        }
    }

    /**
     * One recorded update.
     */
    public static final class UpdateRow {
        public final String id;
        public final String kind;
        public final Instant observedAt;
        public final boolean unread;
        //empty unless kind is CHANGED
        public final List<ChangeRow> changes;

        public UpdateRow(final String id, final String kind, final Instant observedAt,
                         final boolean unread, final List<ChangeRow> changes) {
            this.id = Objects.requireNonNull(id);
            this.kind = Objects.requireNonNull(kind);
            this.observedAt = Objects.requireNonNull(observedAt);
            this.unread = unread;
            this.changes = List.copyOf(changes);
        }
    }

    /**
     * One changed field; either value is empty when the source did not
     * supply it.
     */
    public static final class ChangeRow {
        public final String field;
        public final Optional<String> previousValue;
        public final Optional<String> newValue;

        public ChangeRow(final String field, final Optional<String> previousValue,
                         final Optional<String> newValue) {
            this.field = Objects.requireNonNull(field);
            this.previousValue = Objects.requireNonNull(previousValue);
            this.newValue = Objects.requireNonNull(newValue);
        }
    }

}
