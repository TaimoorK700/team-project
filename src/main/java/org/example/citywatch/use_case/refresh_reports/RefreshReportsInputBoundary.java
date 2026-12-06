package org.example.citywatch.use_case.refresh_reports;

public interface RefreshReportsInputBoundary {
    /**
     * Refreshes every configured source independently;
     * performs network calls, so callers must not run it on the Swing event
     * thread.
     */
    void refresh();
}
