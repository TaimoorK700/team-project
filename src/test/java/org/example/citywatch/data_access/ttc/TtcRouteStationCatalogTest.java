package org.example.citywatch.data_access.ttc;

import org.example.citywatch.entity.TransitSubscription;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class TtcRouteStationCatalogTest {
    // ---------- helper rows copied from the real TTC files ----------

    // Header, a subway line, and a bus route
    private static final List<String> ROUTES = List.of(
            "route_id,agency_id,route_short_name,route_long_name,route_desc,route_type,route_url,route_color,route_text_color",
            "1,1,1,Line 1 (Yonge-University),,1,,D5C82B,000000",
            "10,1,10,Van Horne,,3,,ED1C24,FFFFFF"
    );

    // Header, 2 subway platforms of one station, 1 LRT platform, 1 street stop, 1 bus bay inside the station
    private static final List<String> STOPS = List.of(
            "stop_id,stop_code,stop_name,stop_desc,stop_lat,stop_lon,zone_id,stop_url,location_type,parent_station,stop_timezone,wheelchair_boarding",
            "15659,15659,Finch West Station - Northbound Platform,,43.764855,-79.491118,,,,,,1",
            "15658,15658,Finch West Station - Southbound Platform,,43.764855,-79.491118,,,,,,1",
            "16069,16069,Cedarvale Station Eastbound Platform,,0,0,,,,,,1",
            "662,662,Danforth Rd at Kennedy Rd,,43.714379,-79.260939,,,,,,1",
            "14708,14708,Kennedy Station - Platform A,,43.732502,-79.263315,,,,,,1"
    );

    // ---------- toRoutes tests ----------

    // Success case: each row of routes.txt becomes a TransitSubscription with
    // type ROUTE, its route id, a readable name, and no associated stop ids
    @Test
    void testToRoutesValidRows() {
        List<TransitSubscription> routes = TtcRouteStationCatalog.toRoutes(ROUTES);

        assertEquals(2, routes.size());
        assertEquals("1", routes.get(0).getServiceId());
        assertEquals("Line 1 (Yonge-University)", routes.get(0).getDisplayName());
        assertEquals("10 Van Horne", routes.get(1).getDisplayName());
        assertEquals(TransitSubscription.Type.ROUTE, routes.get(0).getType());
        assertEquals(TransitSubscription.Type.ROUTE, routes.get(1).getType());
        assertTrue(routes.get(1).getAssociatedStopIds().isEmpty());
    }

    // Atypical behaviour: a file without a needed column is rejected
    @Test
    void testToRoutesMissingColumn() {
        List<String> noRouteId = List.of("agency_id,route_short_name,route_long_name", "1,10,Van Horne");

        // assertThrows: passes only if the code inside () -> ... throws this exception
        assertThrows(IllegalArgumentException.class, () -> TtcRouteStationCatalog.toRoutes(noRouteId));
    }

    // ---------- toStations tests ----------

    // Data structure consistency: platforms of the same station are grouped under one station
    @Test
    void testToStationsGroupsPlatforms() {
        List<TransitSubscription> stations = TtcRouteStationCatalog.toStations(STOPS);
        TransitSubscription finchWest = stations.get(0);

        assertEquals(TransitSubscription.Type.STATION, finchWest.getType());
        assertEquals("Finch West Station", finchWest.getServiceId());
        assertEquals(Set.of("15659", "15658"), finchWest.getAssociatedStopIds());
    }

    // Boundary case: LRT platform names have no dash but still match
    @Test
    void testToStationsLrtName() {
        List<TransitSubscription> stations = TtcRouteStationCatalog.toStations(STOPS);

        assertEquals("Cedarvale Station", stations.get(1).getServiceId());
        assertEquals(Set.of("16069"), stations.get(1).getAssociatedStopIds());
    }

    // Atypical behaviour: street stops and bus bays are not stations
    @Test
    void testToStationsSkipsNonPlatforms() {
        List<TransitSubscription> stations = TtcRouteStationCatalog.toStations(STOPS);

        List<String> stationIds = new ArrayList<>();
        Set<String> allStopIds = new HashSet<>();
        for (TransitSubscription station : stations) {
            stationIds.add(station.getServiceId());
            allStopIds.addAll(station.getAssociatedStopIds());
        }

        assertEquals(List.of("Finch West Station", "Cedarvale Station"), stationIds);
        assertFalse(allStopIds.contains("662"));
        assertFalse(allStopIds.contains("14708"));
    }

    // Boundary case: York University has no "Station" in its name, and Union's platforms end with "Towards ..."
    //      toStations still turns both into STATION entries.
    @Test
    void testToStationsUnusualNames() {
        List<String> unusual = List.of(
                STOPS.get(0),
                "15666,15666,York University - Northbound Platform,,43.774106,-79.499831,,,,,,1",
                "15667,15667,York University - Southbound Platform,,43.774106,-79.499831,,,,,,1",
                "13815,13815,Union Station - Northbound Platform Towards Vaughan Metropolitan Centre,,43.645313,-79.380603,,,,,,1",
                "13816,13816,Union Station - Northbound Platform Towards Finch,,43.645313,-79.380603,,,,,,1"
        );

        List<TransitSubscription> stations = TtcRouteStationCatalog.toStations(unusual);

        assertEquals(2, stations.size());
        assertEquals("York University", stations.get(0).getServiceId());
        assertEquals(Set.of("15666", "15667"), stations.get(0).getAssociatedStopIds());
        assertEquals("Union Station", stations.get(1).getServiceId());
        assertEquals(Set.of("13815", "13816"), stations.get(1).getAssociatedStopIds());
    }

    // ---------- real files ----------

    // Success case: the bundled TTC files load, and find() works for both types ROUTE and STATION
    @Test
    void testFindWithRealFiles() throws DataAccessException {
        TtcRouteStationCatalog catalog = new TtcRouteStationCatalog();

        // line1 = Optional[ type=ROUTE, serviceId="1", displayName="Line 1 (Yonge-University)", associatedStopIds={} ]
        Optional<TransitSubscription> line1 = catalog.find(TransitSubscription.Type.ROUTE, "1");

        // sheppardWest = Optional[ type=STATION, serviceId="Sheppard West Station",
        //          displayName="Sheppard West Station", associatedStopIds={"14945", "14110"} ]
        Optional<TransitSubscription> sheppardWest = catalog.find(TransitSubscription.Type.STATION, "Sheppard West Station");

        // orElseThrow (not in the course notes): gets the value inside the Optional, or fails if it is empty
        assertEquals("Line 1 (Yonge-University)", line1.orElseThrow().getDisplayName());
        assertEquals(Set.of("14945", "14110"), sheppardWest.orElseThrow().getAssociatedStopIds());
    }

    // Atypical behaviour: an id that is not in the catalog is not found
    @Test
    void testFindUnknownId() throws DataAccessException {
        TtcRouteStationCatalog catalog = new TtcRouteStationCatalog();

        assertTrue(catalog.find(TransitSubscription.Type.ROUTE, "99999").isEmpty());
        assertTrue(catalog.find(TransitSubscription.Type.STATION, "1").isEmpty());
    }
}
