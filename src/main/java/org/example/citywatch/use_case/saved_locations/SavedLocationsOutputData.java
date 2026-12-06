package org.example.citywatch.use_case.saved_locations;

import java.util.List;

public final class SavedLocationsOutputData {
    public final List<LocationData> locations;

    public SavedLocationsOutputData(final List<LocationData> locations) {
        this.locations = List.copyOf(locations);
    }

    public static final class LocationData {
        public final String id;
        public final String label;
        public final String address;
        public final double radiusMetres;

        LocationData(final String id, final String label, final String address,
                     final double radiusMetres) {
            this.id = id;
            this.label = label;
            this.address = address;
            this.radiusMetres = radiusMetres;
        }
    }
}
