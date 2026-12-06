package org.example.citywatch.use_case.ttc_disruptions;

public interface TtcDisruptionsOutputBoundary {
    void presentDisruptions(TtcDisruptionsOutputData data);

    void presentError(String message);
}
