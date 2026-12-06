package org.example.citywatch.interface_adapter.road_dashboard;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;

import java.util.Optional;

public final class RoadDashboardViewModel {
    public static final String PAGE_PROPERTY = "page";

    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private Page page;
    private String error = "";

    public Page getPage() {
        return page;
    }

    public String getError() {
        return error;
    }

    // Tell the view to redraw whenever the presenter publishes a page or an
    // error.
    void showPage(final Page page) {
        this.page = page;
        error = "";
        changes.firePropertyChange(PAGE_PROPERTY, null, page);
    }

    void showError(final String message) {
        error = message;
        changes.firePropertyChange(PAGE_PROPERTY, null, message);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public static final class LocationChoice {
        public final String id;
        public final String label;

        LocationChoice(final String id, final String label) {
            this.id = id;
            this.label = label;
        }
    }

    public static final class Page {
        public final List<LocationChoice> locations;
        public final List<String> categories;
        public final Optional<String> selectedLocationId;
        public final Optional<String> selectedCategory;
        public final List<Row> rows;
        public final String message;
        public final String lastRetrievedText;

        Page(final List<LocationChoice> locations, final List<String> categories,
             final Optional<String> selectedLocationId,
             final Optional<String> selectedCategory,
             final List<Row> rows, final String message, final String lastRetrievedText) {
            this.locations = List.copyOf(locations);
            this.categories = List.copyOf(categories);
            this.selectedLocationId = selectedLocationId;
            this.selectedCategory = selectedCategory;
            this.rows = List.copyOf(rows);
            this.message = message;
            this.lastRetrievedText = lastRetrievedText;
        }
    }

    public static final class Row {
        public final String text;
        public final String sourceRecordId;

        Row(final String text, final String sourceRecordId) {
            this.text = text;
            this.sourceRecordId = sourceRecordId;
        }
    }
}
