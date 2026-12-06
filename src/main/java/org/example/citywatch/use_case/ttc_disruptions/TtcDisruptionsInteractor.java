package org.example.citywatch.use_case.ttc_disruptions;

import org.example.citywatch.entity.EffectivePeriod;
import org.example.citywatch.entity.Incident;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.entity.TransitSubscription;
import org.example.citywatch.entity.UserProfile;
import org.example.citywatch.use_case.gateway.DataAccessException;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.IncidentSnapshot;
import org.example.citywatch.use_case.gateway.ProfileRepository;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputData.AlertRow;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsOutputData.PeriodRow;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Shows the TTC alerts that affect the user's route and station subscriptions.
 * Reads the latest saved TTC alerts from cache for the screen to open faster
 * and works offline.
 */
public class TtcDisruptionsInteractor implements TtcDisruptionsInputBoundary {

    private final IncidentCache cache;
    private final ProfileRepository profiles;
    private final TtcAlertMatcher matcher;
    private final TtcDisruptionsOutputBoundary output;

    public TtcDisruptionsInteractor(final IncidentCache cache,
                                    final ProfileRepository profiles,
                                    final TtcAlertMatcher matcher,
                                    final TtcDisruptionsOutputBoundary output) {
        this.cache = cache;
        this.profiles = profiles;
        this.matcher = matcher;
        this.output = output;
    }

    @Override
    public void load() {
        TtcDisruptionsOutputData data;
        try {
            Optional<IncidentSnapshot> snapshot =
                    cache.getLatestSnapshot(IncidentSource.TTC);
            List<Incident> alerts = snapshot.map(IncidentSnapshot::getIncidents)
                    .orElse(List.of());
            Optional<Instant> retrievedAt =
                    snapshot.map(IncidentSnapshot::getRetrievedAt);

            Set<TransitSubscription> subscriptionSet = profiles.load()
                    .map(UserProfile::getTransitSubscriptions)
                    .orElse(Set.of());

            TtcAlertMatcher.Result result =
                    matcher.match(alerts, subscriptionSet);
            data = toOutputData(retrievedAt, !subscriptionSet.isEmpty(),
                    result);
        } catch (DataAccessException e) {
            output.presentError(e.getMessage());
            return;
        }
        output.presentDisruptions(data);
    }

    private static TtcDisruptionsOutputData toOutputData(
            final Optional<Instant> retrievedAt, final boolean hasSubscriptions,
            final TtcAlertMatcher.Result result) {
        List<AlertRow> matchRows = new ArrayList<>();
        for (TtcAlertMatcher.Match match : result.matches) {
            matchRows.add(toAlertRow(match.alert, match.affected));
        }
        List<AlertRow> advisoryRows = new ArrayList<>();
        for (Incident alert : result.generalAdvisories) {
            advisoryRows.add(toAlertRow(alert, Set.of()));
        }
        return new TtcDisruptionsOutputData(retrievedAt, hasSubscriptions,
                matchRows, advisoryRows);
    }

    private static AlertRow toAlertRow(final Incident alert,
                                       final Set<TransitSubscription> affected) {
        List<String> names = new ArrayList<>();
        for (TransitSubscription subscription : affected) {
            names.add(subscription.getDisplayName());
        }
        names.sort(null);

        List<PeriodRow> periods = new ArrayList<>();
        for (EffectivePeriod period : alert.getEffectivePeriods()) {
            periods.add(new PeriodRow(period.getStart(), period.getEnd()));
        }
        return new AlertRow(alert.getKey().getSourceRecordId(),
                alert.getTitle(), alert.getDescription(),
                names, periods, alert.getSourceUrl());
    }
}
