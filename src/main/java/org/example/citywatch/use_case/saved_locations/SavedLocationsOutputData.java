package org.example.citywatch.use_case.saved_locations;

import java.util.List;

public final class SavedLocationsOutputData {
    public final List<LocationData> locations;

    public SavedLocationsOutputData(List<LocationData> locations) {
        this.locations = List.copyOf(locations);
    }

    public static final class LocationData {
        public final String id;
        public final String label;
        public final String address;
        public final double radiusMetres;

        LocationData(String id, String label, String address,
                     double radiusMetres) {
            this.id = id;
            this.label = label;
            this.address = address;
            this.radiusMetres = radiusMetres;
        }
    }
}
