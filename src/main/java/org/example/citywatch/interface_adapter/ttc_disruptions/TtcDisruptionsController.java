package org.example.citywatch.interface_adapter.ttc_disruptions;

import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsInputBoundary;

public class TtcDisruptionsController {
    private final TtcDisruptionsInputBoundary interactor;

    public TtcDisruptionsController(final TtcDisruptionsInputBoundary interactor) {
        this.interactor = interactor;
    }

    public void load() {
        interactor.load();
    }
}
