package org.example.citywatch.use_case.gateway;

import org.example.citywatch.entity.Coordinates;

import java.util.List;

public interface AddressGeocoder {
    List<Match> lookup(String address) throws DataAccessException;

    final class Match {
        public final String address;
        public final String municipality;
        public final Coordinates coordinates;
        public final boolean exact;

        public Match(final String address, final String municipality,
                     final Coordinates coordinates,
                     final boolean exact) {
            this.address = address;
            this.municipality = municipality;
            this.coordinates = coordinates;
            this.exact = exact;
        }

        @Override
        public String toString() {
            return address + " (" + municipality + ")";
        }
    }
}
