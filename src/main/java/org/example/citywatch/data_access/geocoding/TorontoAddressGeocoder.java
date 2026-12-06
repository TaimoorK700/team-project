package org.example.citywatch.data_access.geocoding;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.citywatch.entity.Coordinates;
import org.example.citywatch.use_case.gateway.AddressGeocoder;
import org.example.citywatch.use_case.gateway.DataAccessException;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public final class TorontoAddressGeocoder implements AddressGeocoder {
    private static final String ENDPOINT =
            "https://map.toronto"
                    + ".ca/cotgeocoder/rest/geocoder/findAddressCandidates";
    private static final String UNAVAILABLE =
            "Toronto address lookup is unavailable. Please retry.";

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(5))
            .build();
    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public List<Match> lookup(final String address) throws DataAccessException {
        String query = "?singleLine=" + URLEncoder.encode(address,
                StandardCharsets.UTF_8)
                + "&retRowLimit=10&matchAddress=1&matchIntersection=0"
                + "&matchPlacename=0&matchPostalCode=0";

        HttpRequest request =
                HttpRequest.newBuilder(URI.create(ENDPOINT + query))
                        .timeout(Duration.ofSeconds(10))
                        .header("Accept", "application/json")
                        .GET()
                        .build();

        try {
            HttpResponse<String> response = client.send(
                    request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new DataAccessException(UNAVAILABLE);
            }

            JsonNode body = mapper.readTree(response.body());
            JsonNode rows =
                    body == null ? null : body.path("result").path("rows");
            if (rows == null || !rows.isArray()) {
                throw new DataAccessException(UNAVAILABLE);
            }

            List<Match> matches = new ArrayList<>();
            for (JsonNode row : rows) {
                String matchedAddress = row.path("ADDRESS_FULL").asText("");
                String municipality =
                        row.path("MUNICIPALITY").asText("Toronto");
                JsonNode latitude = row.path("LATITUDE");
                JsonNode longitude = row.path("LONGITUDE");

                if (matchedAddress.isBlank() || !latitude.isNumber()
                        || !longitude.isNumber()) {
                    throw new DataAccessException(UNAVAILABLE);
                }

                matches.add(new Match(matchedAddress, municipality,
                        new Coordinates(latitude.doubleValue(),
                                longitude.doubleValue()),
                        "MATCH".equals(row.path("MATCHTYPE").asText())));
            }
            return matches;
        } catch (HttpTimeoutException exception) {
            throw new DataAccessException(
                    "Toronto address lookup timed out. Please retry.",
                    exception);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new DataAccessException(
                    "Address lookup was interrupted. Please retry.", exception);
        } catch (IOException | IllegalArgumentException exception) {
            throw new DataAccessException(UNAVAILABLE, exception);
        }
    }
}
