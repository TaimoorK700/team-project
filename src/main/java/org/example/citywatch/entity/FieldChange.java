package org.example.citywatch.entity;

import java.util.Objects;
import java.util.Optional;

/**
 * Immutable shared value used by CityWatch.
 */
public final class FieldChange {
    private final Optional<String> previousValue;
    private final Optional<String> newValue;

    public FieldChange(final Optional<String> previousValue,
                       final Optional<String> newValue) {
        if (previousValue.equals(newValue)) {
            throw new IllegalArgumentException("Values did not change");
        }
        this.previousValue = Objects.requireNonNull(previousValue);
        this.newValue = Objects.requireNonNull(newValue);
    }

    public Optional<String> getPreviousValue() {
        return previousValue;
    }

    public Optional<String> getNewValue() {
        return newValue;
    }

}
