package org.example.citywatch.interface_adapter.bookmark_updates;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class BookmarkUpdatesViewModel {
    public static final String UPDATES_PROPERTY = "updates";
    public static final String ERROR_PROPERTY = "error";
    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private Report report;
    private String error;

    /**
     * Returns the report being shown, or empty before any bookmark has been
     * opened.
     */
    public Optional<Report> getReport() {
        return Optional.ofNullable(report);
    }

    public String getError() {
        return error;
    }

    /**
     * Replaces the shown report, clears any error, then notifies listeners.
     */
    public void showReport(final Report report) {
        this.report = Objects.requireNonNull(report);
        this.error = "";
        changes.firePropertyChange(UPDATES_PROPERTY, null, report);
    }

    /**
     * Shows an error and leaves the current report unchanged.
     */
    public void showError(final String message) {
        this.error = Objects.requireNonNull(message);
        changes.firePropertyChange(ERROR_PROPERTY, null, message);
    }

    /**
     * Stops showing any report, e.g. after its bookmark is removed, then
     * notifies listeners.
     */
    public void clear() {
        this.report = null;
        this.error = "";
        changes.firePropertyChange(UPDATES_PROPERTY, null, null);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /**
     * One opened bookmark, formatted for display.
     */
    public static final class Report {
        public final String source;
        public final String sourceRecordId;
        public final String title;
        //"No longer listed by source", "Details unavailable", or ""
        public final String listingText;
        public final List<String> detailLines;
        public final String summaryText;
        //"Marked as reviewed." after a review, otherwise ""
        public final String message;
        //newest first
        public final List<UpdateItem> updates;
        //the newest update on screen; what "Mark as reviewed" sends
        public final Optional<String> newestUpdateId;
        public final boolean hasUnread;

        public Report(final String source, final String sourceRecordId, final String title,
                      final String listingText, final List<String> detailLines,
                      final String summaryText,
                      final String message, final List<UpdateItem> updates,
                      final boolean hasUnread) {
            this.source = Objects.requireNonNull(source);
            this.sourceRecordId = Objects.requireNonNull(sourceRecordId);
            this.title = Objects.requireNonNull(title);
            this.listingText = Objects.requireNonNull(listingText);
            this.detailLines = List.copyOf(detailLines);
            this.summaryText = Objects.requireNonNull(summaryText);
            this.message = Objects.requireNonNull(message);
            this.updates = List.copyOf(updates);
            this.newestUpdateId = this.updates.isEmpty()
                    ? Optional.empty() : Optional.of(this.updates.get(0).id);
            this.hasUnread = hasUnread;
        }
    }

    /**
     * One recorded update, formatted for display.
     */
    public static final class UpdateItem {
        public final String id;
        public final String kindText;
        public final String observedAtText;
        public final boolean unread;
        public final List<String> changeLines;

        public UpdateItem(final String id, final String kindText, final String observedAtText,
                          final boolean unread, final List<String> changeLines) {
            this.id = Objects.requireNonNull(id);
            this.kindText = Objects.requireNonNull(kindText);
            this.observedAtText = Objects.requireNonNull(observedAtText);
            this.unread = unread;
            this.changeLines = List.copyOf(changeLines);
        }
    }
}
