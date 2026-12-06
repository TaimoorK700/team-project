package org.example.citywatch.use_case.transit_subscriptions;

import org.example.citywatch.entity.TransitSubscription;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.test_support.InMemoryProfileRepository;
import org.example.citywatch.use_case.gateway.TransitCatalog;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

public class TransitSubscriptionsInteractorTest {
    // ---------- sample catalog entries ----------

    private static final TransitSubscription LINE_1 = new TransitSubscription(
            TransitSubscription.Type.ROUTE, "1", "Line 1 (Yonge-University)", Set.of());
    private static final TransitSubscription FINCH_WEST = new TransitSubscription(
            TransitSubscription.Type.STATION, "Finch West Station", "Finch West Station", Set.of("15659", "15658"));

    private InMemoryProfileRepository profiles;
    private RecordingOutput output;
    private TransitSubscriptionsInteractor interactor;

    // Runs before every test, so each test starts with an empty profile and a new presenter
    @BeforeEach
    void setUp() {
        profiles = new InMemoryProfileRepository();
        output = new RecordingOutput();
        interactor = new TransitSubscriptionsInteractor(profiles, new FakeCatalog(), output);
    }

    // ---------- helpers ----------

    // The controller sends the type as text ("ROUTE" / "STATION"), so turn the enum into its name
    private static TransitSubscriptionsInputData input(TransitSubscription.Type type, String serviceId) {
        String typeText;
        if (type == null) {
            typeText = null;
        } else {
            typeText = type.name();
        }

        return new TransitSubscriptionsInputData(typeText, serviceId);
    }

    // The subscriptions currently saved in the profile (empty if nothing was saved)
    private Set<TransitSubscription> savedSubscriptions() {
        Optional<UserProfile> profile = profiles.load();
        if (profile.isEmpty()) {
            return Set.of();
        }
        return profile.get().getTransitSubscriptions();
    }

    // Fake catalog with only Line 1 and Finch West, so tests don't depend on the real TTC files
    private static final class FakeCatalog implements TransitCatalog {
        @Override
        public List<TransitSubscription> listServices() {
            return List.of(LINE_1, FINCH_WEST);
        }

        @Override
        public Optional<TransitSubscription> find(TransitSubscription.Type type, String serviceId) {
            for (TransitSubscription service : listServices()) {
                if (service.getType() == type && service.getServiceId().equals(serviceId)) {
                    return Optional.of(service);
                }
            }
            return Optional.empty();
        }
    }

    // Fake presenter that just remembers the last thing the interactor sent
    private static final class RecordingOutput implements TransitSubscriptionsOutputBoundary {
        private TransitSubscriptionsOutputData data;
        private String error;

        @Override
        public void presentSubscriptions(TransitSubscriptionsOutputData data) {
            this.data = data;
            this.error = null;
        }

        @Override
        public void presentError(String message) {
            this.error = message;
        }
    }

    // ---------- tests ----------

    // Success case: adding a station saves it with its stop ids and shows it on screen
    @Test
    void testAddStation() {
        interactor.add(input(TransitSubscription.Type.STATION, "Finch West Station"));

        assertNull(output.error);
        assertEquals(TransitSubscriptionsOutputData.Outcome.ADDED, output.data.outcome);
        assertEquals(Set.of(FINCH_WEST), savedSubscriptions());
        TransitSubscription savedStation = savedSubscriptions().iterator().next();
        assertEquals(Set.of("15659", "15658"), savedStation.getAssociatedStopIds());
        assertEquals("Finch West Station", output.data.subscriptions.get(0).displayName);
    }

    // Success case: removing one subscription keeps the others
    @Test
    void testRemoveRoute() {
        interactor.add(input(TransitSubscription.Type.ROUTE, "1"));
        interactor.add(input(TransitSubscription.Type.STATION, "Finch West Station"));

        interactor.remove(input(TransitSubscription.Type.ROUTE, "1"));

        assertNull(output.error);
        assertEquals(TransitSubscriptionsOutputData.Outcome.REMOVED, output.data.outcome);
        assertEquals(Set.of(FINCH_WEST), savedSubscriptions());
        assertEquals(1, output.data.subscriptions.size());
    }

    // Atypical behaviour: adding the same route twice keeps one saved entry and gives feedback
    @Test
    void testAddDuplicate() {
        interactor.add(input(TransitSubscription.Type.ROUTE, "1"));
        interactor.add(input(TransitSubscription.Type.ROUTE, "1"));

        assertNull(output.error);
        assertEquals(TransitSubscriptionsOutputData.Outcome.ALREADY_SUBSCRIBED, output.data.outcome);
        assertEquals(Set.of(LINE_1), savedSubscriptions());
        assertEquals(1, output.data.subscriptions.size());
    }

    // Atypical behaviour: an id that is not in the catalog is rejected and nothing is saved
    @Test
    void testAddInvalidId() {
        interactor.add(input(TransitSubscription.Type.ROUTE, "9999"));

        assertEquals("Unknown TTC route or station: 9999", output.error);
        assertNull(output.data);
        assertTrue(savedSubscriptions().isEmpty());
    }

    // Atypical behaviour: pressing Add with nothing selected shows a message
    @Test
    void testAddNothingSelected() {
        interactor.add(input(null, ""));

        assertEquals("Select a route or station.", output.error);
        assertTrue(savedSubscriptions().isEmpty());
    }

    // Atypical behaviour: a type text the interactor does not know is rejected and nothing is saved
    //      text type should be either ROUTE or STATION.
    @Test
    void testAddUnknownType() {
        interactor.add(new TransitSubscriptionsInputData("BUS", "1"));

        assertEquals("Select a route or station.", output.error);
        assertTrue(savedSubscriptions().isEmpty());
    }
}