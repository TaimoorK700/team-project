package org.example.citywatch.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Immutable shared value used by CityWatch.
 */
public final class UserProfile {
    private final String id;
    private final List<SavedLocation> savedLocations;
    private final UserPreferences preferences;
    private final Set<TransitSubscription> transitSubscriptions;
    private final Map<IncidentKey, Bookmark> bookmarks;

    public UserProfile(final String id, final List<SavedLocation> savedLocations,
                       final UserPreferences preferences,
                       final Set<TransitSubscription> transitSubscriptions,
                       final Map<IncidentKey, Bookmark> bookmarks) {
        Set<String> ids = new HashSet<>();
        for (SavedLocation location : savedLocations) {
            if (!ids.add(location.getId())) {
                throw new IllegalArgumentException("Duplicate location ID");
            }
        }
        bookmarks.forEach((key, bookmark) -> {
            if (!key.equals(bookmark.getIncidentKey())) {
                throw new IllegalArgumentException("Bookmark key mismatch");
            }
        });
        this.id = Checks.text(id);
        this.savedLocations = List.copyOf(savedLocations);
        this.preferences = Objects.requireNonNull(preferences);
        this.transitSubscriptions = Set.copyOf(transitSubscriptions);
        this.bookmarks = Map.copyOf(bookmarks);
    }

    public String getId() {
        return id;
    }

    public List<SavedLocation> getSavedLocations() {
        return savedLocations;
    }

    public UserPreferences getPreferences() {
        return preferences;
    }

    public Set<TransitSubscription> getTransitSubscriptions() {
        return transitSubscriptions;
    }

    public Map<IncidentKey, Bookmark> getBookmarks() {
        return bookmarks;
    }

    public static UserProfile empty(final String id) {
        return new UserProfile(id, List.of(), UserPreferences.defaults(),
                Set.of(), Map.of());
    }

    public UserProfile withSavedLocations(final List<SavedLocation> values) {
        return new UserProfile(id, values, preferences, transitSubscriptions,
                bookmarks);
    }

    public UserProfile withPreferences(final UserPreferences value) {
        return new UserProfile(id, savedLocations, value, transitSubscriptions,
                bookmarks);
    }

    public UserProfile withTransitSubscriptions(
            final Set<TransitSubscription> values) {
        return new UserProfile(id, savedLocations, preferences, values,
                bookmarks);
    }

    public UserProfile withBookmarks(final Map<IncidentKey, Bookmark> values) {
        return new UserProfile(id, savedLocations, preferences,
                transitSubscriptions, values);
    }

}
