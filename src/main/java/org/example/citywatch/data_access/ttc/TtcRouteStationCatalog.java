package org.example.citywatch.data_access.ttc;

import org.example.citywatch.entity.TransitSubscription;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.TransitCatalog;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class TtcRouteStationCatalog implements TransitCatalog {
    static final String ROUTES_FILE = "/ttc/routes.txt";
    static final String STOPS_FILE = "/ttc/stops.txt";

    // Matches train platforms and captures the station name (group 1):
    //      "Finch West Station - Northbound Platform" -> "Finch West Station"
    //      "Wynford Station Eastbound Platform"       -> "Wynford Station"
    //      "York University - Northbound Platform"    -> "York University"
    //      "Union Station - Northbound Platform Towards Finch" -> "Union
    //      Station"
    // Matches only train platforms and not buses because a station
    // subscription is about train service there;
    // bus problems reach users through the bus route they follow.
    private static final Pattern PLATFORM = Pattern.compile(
            "^(.+?)(?: -)? (?:Northbound|Southbound|Eastbound|Westbound"
                    + "|Subway|LRT) Platform(?: Towards .+)?$"
    );

    private List<TransitSubscription> services;

    @Override
    public List<TransitSubscription> listServices() throws DataAccessException {
        if (services == null) {
            try {
                List<TransitSubscription> loaded = new ArrayList<>();
                loaded.addAll(toRoutes(readLines(ROUTES_FILE)));
                loaded.addAll(toStations(readLines(STOPS_FILE)));
                services = List.copyOf(loaded);
            } catch (IOException | IllegalArgumentException |
                     IndexOutOfBoundsException e) {
                throw new DataAccessException(
                        "could not load TTC catalog: " + e.getMessage(), e);
            }
        }
        return services;
    }

    @Override
    public Optional<TransitSubscription> find(final TransitSubscription.Type type,
                                              final String serviceId)
            throws DataAccessException {
        for (TransitSubscription service : listServices()) {
            if (service.getType() == type && service.getServiceId()
                    .equals(serviceId)) {
                return Optional.of(service);
            }
        }
        return Optional.empty();
    }

    static List<TransitSubscription> toRoutes(final List<String> lines) {
        // lines = ["route_id,agency_id,route_short_name,...,
        // route_text_color", "1,1,1,Line 1 (Yonge-University),,1,,D5C82B,
        // 000000", ...]
        List<TransitSubscription> routes = new ArrayList<>();

        List<String> headers = columns(lines.get(
                0)); // [route_id, agency_id, route_short_name, ...,
        // route_text_color]
        int idColumn = columnIndex(headers, "route_id");
        int shortColumn = columnIndex(headers, "route_short_name");
        int longColumn = columnIndex(headers, "route_long_name");

        for (String line : lines.subList(1,
                lines.size())) { // line iterates through all the rows of
            // routes.txt except the header
            // line = "1,1,1,Line 1 (Yonge-University),,1,,D5C82B,000000"
            if (line.isBlank()) {
                continue;
            }
            List<String> row =
                    columns(line); // ["1","1","1","Line 1 (Yonge-University)
            // ","","1","","D5C82B","000000"]
            String name = getName(row, longColumn, shortColumn);

            // Routes need no stop ids: alerts are matched to routes by route_id
            routes.add(new TransitSubscription(TransitSubscription.Type.ROUTE,
                    row.get(idColumn), name, Set.of()));
        }

        return routes;
    }

    private static String getName(final List<String> row, final int longColumn,
                                  final int shortColumn) {
        String longName =
                row.get(longColumn); // longName = "Line 1 (Yonge-University)"

        String name;
        if (longName.startsWith("Line")) {
            // subway/LRT: long name already contains the line number
            // name = "Line 1 (Yonge-University)"
            name = longName;
        } else {
            // bus/streetcar: longName only contains the street or
            // destination name, which may be the same for many of them
            // put the number in front of the longName
            name = row.get(shortColumn) + " " + longName;
        }
        return name;
    }

    /**
     * Groups rail platform stops by station name.
     *
     * @param lines all lines of stops.txt, including the header line
     * @return list of stations where each station holds the stop ids of its
     * platforms
     */
    static List<TransitSubscription> toStations(final List<String> lines) {

        List<String> headers = columns(lines.get(
                0)); // ["stop_id","stop_code",...,"wheelchair_boarding"]
        int idColumn = columnIndex(headers, "stop_id");
        int nameColumn = columnIndex(headers, "stop_name");

        Map<String, Set<String>> stationToPlatforms = new LinkedHashMap<>();
        for (String line : lines.subList(1, lines.size())) {
            // e.g., line = "15659,15659,Finch West Station - Northbound
            // Platform,,43.764855,-79.491118,,,,,,1"
            if (line.isBlank()) {
                continue;
            }
            // row = ["15659","15659","Finch West Station - Northbound
            // Platform",...,"1"]
            List<String> row = columns(line);

            Matcher matcher = PLATFORM.matcher(row.get(nameColumn));
            // stop name = "Finch West Station - Northbound Platform"
            // bus bays such as "Kennedy Station - Platform B" don't match
            if (matcher.matches()) {
                String stationName = matcher.group(1); // "Finch West Station"
                String stopId = row.get(idColumn); // "15659"

                if (!stationToPlatforms.containsKey(stationName)) {
                    stationToPlatforms.put(stationName, new HashSet<>());
                }
                stationToPlatforms.get(stationName).add(stopId);
            }
        }

        // GTFS has no station id, so the station name will be used as both
        // the id and the display name.
        List<TransitSubscription> stations = new ArrayList<>();
        for (Map.Entry<String, Set<String>> entry :
                stationToPlatforms.entrySet()) {
            stations.add(
                    new TransitSubscription(
                            TransitSubscription.Type.STATION, entry.getKey(),
                            entry.getKey(), entry.getValue()
                    )
            );
        }
        return stations;
    }

    // Finds a column by its header name; fails with a clear message if the
    // file format changed
    private static int columnIndex(final List<String> headers, final String name) {
        int index = headers.indexOf(name);
        if (index < 0) {
            throw new IllegalArgumentException("missing column " + name);
        }
        return index;
    }

    private static List<String> columns(final String line) {
        return Arrays.asList(line.split(",", -1));
    }

    private static List<String> readLines(final String resource) throws IOException {
        InputStream stream =
                TtcRouteStationCatalog.class.getResourceAsStream(resource);

        if (stream == null) {
            throw new IOException("missing resource " + resource);
        }

        List<String> lines = new ArrayList<>();
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                lines.add(line);
            }
        }
        return lines;
    }
}
