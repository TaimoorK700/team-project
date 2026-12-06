package org.example.citywatch.interface_adapter.refresh_reports;

import org.example.citywatch.use_case.refresh_reports.RefreshReportsInputBoundary;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.atomic.AtomicBoolean;

public class RefreshReportsController {
    private final RefreshReportsInputBoundary interactor;
    private final Executor background;
    private final AtomicBoolean running = new AtomicBoolean(false);

    public RefreshReportsController(final RefreshReportsInputBoundary interactor,
                                    final Executor background) {
        this.interactor = Objects.requireNonNull(interactor);
        this.background = Objects.requireNonNull(background);
    }

    public boolean refresh() {
        if (!running.compareAndSet(false, true)) {
            return false;
        }
        try {
            background.execute(() -> {
                try {
                    interactor.refresh();
                } finally {
                    running.set(false);
                }
            });
        } catch (RejectedExecutionException e) {
            running.set(false);
            throw e;
        }
        return true;
    }
}
