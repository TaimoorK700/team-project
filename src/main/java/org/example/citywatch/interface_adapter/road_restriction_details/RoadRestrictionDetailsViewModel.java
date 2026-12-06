package org.example.citywatch.interface_adapter.road_restriction_details;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;

public final class RoadRestrictionDetailsViewModel {
    public static final String DETAILS_PROPERTY = "roadRestrictionDetails";

    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private String details = "";
    private String error = "";
    private boolean bookmarked;

    public String getDetails() {
        return details;
    }

    public String getError() {
        return error;
    }

    public boolean isBookmarked() {
        return bookmarked;
    }

    public boolean hasDetails() {
        return !details.isEmpty();
    }

    // Change the state together before telling the Swing panel to redraw.
    void showDetails(final String details, final boolean bookmarked) {
        this.details = details;
        this.bookmarked = bookmarked;
        error = "";
        changes.firePropertyChange(DETAILS_PROPERTY, null, details);
    }

    void showError(final String message) {
        details = "";
        bookmarked = false;
        error = message;
        changes.firePropertyChange(DETAILS_PROPERTY, null, message);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }
}
