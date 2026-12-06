package org.example.citywatch.interface_adapter.refresh_reports;

import java.beans.PropertyChangeListener;
import java.beans.PropertyChangeSupport;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

public class RefreshReportsViewModel {
    public static final String REFRESH_PROPERTY = "refresh";
    private final PropertyChangeSupport changes =
            new PropertyChangeSupport(this);
    private List<SourceStatus> statuses = List.of();
    private String summary = "";

    public List<SourceStatus> getStatuses() {
        return statuses;
    }

    public Optional<SourceStatus> getStatus(final String source) {
        return statuses.stream().filter(s -> s.source.equals(source))
                .findFirst();
    }

    public String getSummary() {
        return summary;
    }

    public void showRefresh(final List<SourceStatus> statuses, final String summary) {
        this.statuses = List.copyOf(statuses);
        this.summary = Objects.requireNonNull(summary);
        changes.firePropertyChange(REFRESH_PROPERTY, null, this.statuses);
    }

    public void addPropertyChangeListener(final PropertyChangeListener listener) {
        changes.addPropertyChangeListener(listener);
    }

    public static final class SourceStatus {
        public final String source;
        public final boolean refreshed;
        public final String statusText;
        public final String lastRetrievedText;

        public SourceStatus(final String source, final boolean refreshed,
                            final String statusText, final String lastRetrievedText) {
            this.source = Objects.requireNonNull(source);
            this.refreshed = refreshed;
            this.statusText = Objects.requireNonNull(statusText);
            this.lastRetrievedText = Objects.requireNonNull(lastRetrievedText);
        }
    }
}
