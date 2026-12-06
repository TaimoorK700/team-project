package org.example.citywatch.use_case.road_restriction_details;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.example.citywatch.entity.Bookmark;
import org.example.citywatch.entity.Coordinates;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentKey;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.SavedLocation;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.test_support.InMemoryIncidentCache;
import org.example.citywatch.test_support.InMemoryProfileRepository;
import org.example.citywatch.use_case.gateway.IncidentSnapshot;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoadRestrictionDetailsInteractorTest {
    private static final Instant NOW = Instant.parse("2026-12-03T17:00:00Z");
    private static final IncidentKey KEY = new IncidentKey(IncidentSource.TORONTO_ROAD, "123");
    private static final SavedLocation CAMPUS =
            new SavedLocation("campus", "Campus", new Coordinates(43.6600, -79.3957), 500);
    private static final RoadRestrictionDetailsInputData SELECTED =
            new RoadRestrictionDetailsInputData("123", "campus", "Campus", 320.0);

    // The in-memory versions let us control what the cache and profile contain.
    private final InMemoryIncidentCache cache = new InMemoryIncidentCache();
    private final InMemoryProfileRepository profiles = new InMemoryProfileRepository();
    private final RecordingOutput output = new RecordingOutput();
    private final RoadRestrictionDetailsInteractor interactor =
            new RoadRestrictionDetailsInteractor(cache, profiles, output);

    @Test
    void opensTheSelectedReportAndPreservesTheOriginalMatch() throws Exception {
        Incident other = Incident.builder(new IncidentKey(IncidentSource.TORONTO_ROAD, "456"),
                "Other roadwork").build();
        Incident selected = Incident.builder(KEY, "College Street work")
                .street("College Street").description("Lane restricted").build();
        cache.commit(new IncidentSnapshot(IncidentSource.TORONTO_ROAD, NOW,
                List.of(other, selected)), List.of());

        interactor.open(SELECTED);

        assertEquals(KEY.getSourceRecordId(), output.details.sourceRecordId);
        assertEquals(Optional.of("Lane restricted"),output.details.description);
        assertEquals("campus", output.details.matchedLocationId);
        assertEquals(320.0, output.details.distanceMetres, 1e-9);
        assertTrue(output.details.listed);
        assertFalse(output.details.bookmarked);
        assertEquals("Campus", output.details.matchedLocationLabel);
    }

    @Test
    void opensAReportWithMissingOptionalFields() throws Exception {
        saveReport();

        interactor.open(SELECTED);

        // A report can still open when the source omitted these fields.
        assertEquals(KEY.getSourceRecordId(), output.details.sourceRecordId);
        assertTrue(output.details.street.isEmpty());
        assertTrue(output.details.description.isEmpty());
        assertTrue(output.details.periods.isEmpty());
        assertTrue(output.details.sourceUpdatedAt.isEmpty());
    }

    @Test
    void reportsUnavailableEvenIfAnotherSourceHasTheSameId() throws Exception {
        // The source is part of the key, so TTC report 123 is a different report.
        Incident ttc = Incident.builder(new IncidentKey(IncidentSource.TTC, "123"),
                "Unrelated TTC report").build();
        cache.commit(new IncidentSnapshot(IncidentSource.TTC, NOW, List.of(ttc)), List.of());

        interactor.open(SELECTED);

        assertEquals("This road restriction is unavailable.", output.error);
    }

    @Test
    void showsLastKnownDetailsForAnUnlistedReport() throws Exception {
        saveReport();

        // A successful refresh with zero reports drops it from the live list.
        // The cache still retains its historical details.
        cache.commit(new IncidentSnapshot(IncidentSource.TORONTO_ROAD, NOW.plusSeconds(1),
                List.of()), List.of());
        interactor.open(SELECTED);

        assertEquals(KEY.getSourceRecordId(), output.details.sourceRecordId);
        assertFalse(output.details.listed);
    }

    @Test
    void reportsSavedBookmarkStatusFromTheProfile() throws Exception {
        saveReport();
        profiles.save(UserProfile.empty("local").withBookmarks(
                Map.of(KEY, new Bookmark(KEY, NOW, Optional.empty()))));

        interactor.open(SELECTED);

        assertTrue(output.details.bookmarked);
    }

    private void saveReport() throws Exception {
        Incident report = Incident.builder(KEY, "Road restriction").build();
        cache.commit(new IncidentSnapshot(IncidentSource.TORONTO_ROAD, NOW, List.of(report)), List.of());
    }

    // Capture the interactor's response for assertions without opening a window.
    private static final class RecordingOutput implements RoadRestrictionDetailsOutputBoundary {
        private RoadRestrictionDetailsOutputData details;
        private String error;

        @Override
        public void presentDetails(RoadRestrictionDetailsOutputData data) {
            details = data;
        }

        @Override
        public void presentError(String message) {
            error = message;
        }
    }
}