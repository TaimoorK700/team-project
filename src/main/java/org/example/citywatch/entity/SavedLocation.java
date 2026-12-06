package org.example.citywatch.entity;

import java.util.Objects;

public final class SavedLocation {
    private final String id;
    private final String label;
    private final String address;
    private final Coordinates coordinates;
    private final double radiusMetres;

    public SavedLocation(final String id, final String label,
                         final Coordinates coordinates, final double radiusMetres) {
        this(id, label, "", coordinates, radiusMetres);
    }

    public SavedLocation(final String id, final String label, final String address,
                         final Coordinates coordinates, final double radiusMetres) {
        if (!Double.isFinite(radiusMetres) || radiusMetres <= 0) {
            throw new IllegalArgumentException(
                    "Radius must be finite and positive.");
        }

        this.id = Checks.text(id);
        this.label = Checks.text(label);
        this.address = Objects.requireNonNull(address);
        this.coordinates = Objects.requireNonNull(coordinates,
                "Coordinates are required.");
        this.radiusMetres = radiusMetres;
    }

    public String getAddress() {
        return address;
    }

    public String getId() {
        return id;
    }

    public String getLabel() {
        return label;
    }

    public Coordinates getCoordinates() {
        return coordinates;
    }

    public double getRadiusMetres() {
        return radiusMetres;
    }
}
