package org.example.citywatch.interface_adapter.ttc_disruptions;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;

/**
 * What the TTC Disruptions tab shows.
 */
public class TtcDisruptionsViewModel {
    public static final String DISRUPTIONS_PROPERTY = "disruptions";
    public static final String ERROR_PROPERTY = "error";

    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private List<AlertItem> matches = List.of();
    private List<AlertItem> advisories = List.of();
    private String statusText = "";
    private String emptyText = "";
    private String error = "";

    public List<AlertItem> getMatches() {
        return matches;
    }

    public List<AlertItem> getAdvisories() {
        return advisories;
    }

    public String getStatusText() {
        return statusText;
    }

    public String getEmptyText() {
        return emptyText;
    }

    public String getError() {
        return error;
    }

    public void showDisruptions(List<AlertItem> matches,
                                List<AlertItem> advisories, String statusText,
                                String emptyText) {
        this.matches = List.copyOf(matches);
        this.advisories = List.copyOf(advisories);
        this.statusText = statusText;
        this.emptyText = emptyText;
        this.error = "";

        changes.firePropertyChange(DISRUPTIONS_PROPERTY, null, this.matches);
    }

    public void showError(String message) {
        this.error = Objects.requireNonNull(message);
        changes.firePropertyChange(ERROR_PROPERTY, null, message);
    }

    public void addPropertyChangeListener(PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    /**
     * Represent a single alert formatted.
     */
    public static final class AlertItem {
        public final String alertId;
        public final String label;
        public String title;
        public final String description;
        public final String affectedText;
        public final String timeText;
        public final String sourceUrl;

        public AlertItem(String alertId, String label, String title,
                         String description, String affectedText,
                         String timeText, String sourceUrl) {
            this.alertId = alertId;
            this.label = label;
            this.title = title;
            this.description = description;
            this.affectedText = affectedText;
            this.timeText = timeText;
            this.sourceUrl = sourceUrl;
        }

        @Override
        public String toString() {
            return label;
        }
    }
}
