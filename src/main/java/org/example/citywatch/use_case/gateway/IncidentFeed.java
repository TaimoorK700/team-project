package org.example.citywatch.use_case.gateway;

import org.example.citywatch.entity.IncidentSource;

/**
 * Implementations translate expected network/parsing failures into fetch
 * results.
 */
public interface IncidentFeed {
    IncidentSource getSource();

    IncidentFetchResult fetch();
}
