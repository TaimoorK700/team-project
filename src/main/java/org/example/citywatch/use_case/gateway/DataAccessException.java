package org.example.citywatch.use_case.gateway;


/**
 * Storage/catalog failure that use cases can handle without depending on
 * file APIs.
 */
public class DataAccessException extends Exception {
    public DataAccessException(final String message) {
        super(message);
    }

    public DataAccessException(final String message, final Throwable cause) {
        super(message, cause);
    }
}
