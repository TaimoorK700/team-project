package org.example.citywatch.app;

import org.example.citywatch.data_access.geocoding.TorontoAddressGeocoder;
import org.example.citywatch.entity.IncidentSource;
import org.example.citywatch.data_access.incidents.FileIncidentCache;
import org.example.citywatch.data_access.profile.FileProfileRepository;
import org.example.citywatch.data_access.road.TorontoRoadRestrictionsFeed;
import org.example.citywatch.data_access.ttc.TtcAlertsFeed;
import org.example.citywatch.data_access.ttc.TtcRouteStationCatalog;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesController;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesPresenter;
import org.example.citywatch.interface_adapter.bookmark_updates.BookmarkUpdatesViewModel;
import org.example.citywatch.interface_adapter.bookmarks.BookmarksController;
import org.example.citywatch.interface_adapter.bookmarks.BookmarksPresenter;
import org.example.citywatch.interface_adapter.bookmarks.BookmarksViewModel;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesController;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesPresenter;
import org.example.citywatch.interface_adapter.incident_preferences.IncidentPreferencesViewModel;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsController;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsPresenter;
import org.example.citywatch.interface_adapter.refresh_reports.RefreshReportsViewModel;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardController;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardPresenter;
import org.example.citywatch.interface_adapter.road_dashboard.RoadDashboardViewModel;
import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsController;
import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsPresenter;
import org.example.citywatch.interface_adapter.road_restriction_details.RoadRestrictionDetailsViewModel;
import org.example.citywatch.interface_adapter.saved_locations.SavedLocationsController;
import org.example.citywatch.interface_adapter.saved_locations.SavedLocationsPresenter;
import org.example.citywatch.interface_adapter.saved_locations.SavedLocationsViewModel;
import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsController;
import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsPresenter;
import org.example.citywatch.interface_adapter.transit_subscriptions.TransitSubscriptionsViewModel;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsController;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsPresenter;
import org.example.citywatch.interface_adapter.ttc_disruptions.TtcDisruptionsViewModel;
import org.example.citywatch.use_case.bookmark_updates.BookmarkUpdatesInteractor;
import org.example.citywatch.use_case.bookmarks.BookmarksInteractor;
import org.example.citywatch.use_case.gateway.IncidentCache;
import org.example.citywatch.use_case.gateway.IncidentFeed;
import org.example.citywatch.use_case.gateway.ProfileRepository;
import org.example.citywatch.use_case.incident_preferences.IncidentPreferencesInteractor;
import org.example.citywatch.use_case.refresh_reports.RefreshReportsInteractor;
import org.example.citywatch.use_case.refresh_reports.ReportChangeDetector;
import org.example.citywatch.use_case.road_dashboard.NearbyRoadRestrictionFilter;
import org.example.citywatch.use_case.road_dashboard.NearbyRoadRestrictionMatch;
import org.example.citywatch.use_case.road_dashboard.RoadDashboardInteractor;
import org.example.citywatch.use_case.road_dashboard.RoadRestrictionRanker;
import org.example.citywatch.use_case.road_restriction_details.RoadRestrictionDetailsInteractor;
import org.example.citywatch.use_case.saved_locations.SavedLocationsInteractor;
import org.example.citywatch.use_case.transit_subscriptions.TransitSubscriptionsInteractor;
import org.example.citywatch.use_case.ttc_disruptions.TtcAlertMatcher;
import org.example.citywatch.use_case.ttc_disruptions.TtcDisruptionsInteractor;
import org.example.citywatch.view.MainWindow;
import org.example.citywatch.view.bookmark_updates.BookmarkUpdatesView;
import org.example.citywatch.view.bookmarks.BookmarksView;
import org.example.citywatch.view.incident_preferences.IncidentPreferencesView;
import org.example.citywatch.view.road_dashboard.RoadDashboardView;
import org.example.citywatch.view.road_restriction_details.RoadRestrictionDetailsView;
import org.example.citywatch.view.saved_locations.SavedLocationsView;
import org.example.citywatch.view.transit_subscriptions.TransitSubscriptionsView;
import org.example.citywatch.view.ttc_disruptions.TtcDisruptionsView;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.JSplitPane;
import java.awt.Dimension;
import java.nio.file.Path;
import java.time.Clock;
import java.time.ZoneId;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class AppBuilder {
    // Share this repository with every feature that reads or changes the
    // profile.
    private final ProfileRepository profileRepository;
    // Share this cache with every feature that reads reports (dashboard, TTC
    // view, bookmarks).
    private final IncidentCache incidentCache;
    // One refresh shared by every view with a refresh button; pass both to
    // those views.
    private final RefreshReportsViewModel refreshViewModel =
            new RefreshReportsViewModel();
    private final RefreshReportsController refreshController;
    private final TransitSubscriptionsViewModel transitSubscriptionsViewModel =
            new TransitSubscriptionsViewModel();
    private final BookmarksViewModel bookmarksViewModel =
            new BookmarksViewModel();
    private BookmarksController bookmarksController;

    public AppBuilder() {
        this(new FileProfileRepository(dataFile("profile.properties")),
                new FileIncidentCache(dataFile("incidents.properties")),
                List.of(new TorontoRoadRestrictionsFeed(),
                        new TtcAlertsFeed()));
    }

    public AppBuilder(final ProfileRepository profileRepository,
                      final IncidentCache incidentCache,
                      final List<IncidentFeed> feeds) {
        this.profileRepository = Objects.requireNonNull(profileRepository);
        this.incidentCache = Objects.requireNonNull(incidentCache);
        this.refreshController = createRefreshController(feeds);
    }

    public JFrame build() {
        MainWindow window = new MainWindow();
        SavedLocationsView savedLocations = createSavedLocationsView();
        IncidentPreferencesView preferences = createIncidentPreferencesView();
        TransitSubscriptionsView transitSubscriptions =
                createTransitSubscriptionsView();
        BookmarksView bookmarks = createBookmarksView();
        BookmarkUpdatesView bookmarkUpdates = createBookmarkUpdatesView();
        //opening a bookmark in the list shows its details and updates in the
        // panel
        bookmarks.setOnOpen(bookmarkUpdates::open);
        bookmarks.setOnRemove(bookmarkUpdates::close);
        TtcDisruptionsView ttcDisruptions = createTtcDisruptionsView();

        transitSubscriptionsViewModel.addPropertyChangeListener(event -> {
            if (TransitSubscriptionsViewModel.SUBSCRIPTIONS_PROPERTY.equals(
                    event.getPropertyName())) {
                ttcDisruptions.loadDisruptions();
            }
        });

        // Replace placeholders with wired feature views as they become
        // available.
        window.addView("Saved Locations", savedLocations);
        window.addView("Incident Preferences", preferences);
        window.addView("Road Dashboard", createRoadDashboardView(window));
        window.addView("TTC Subscriptions", transitSubscriptions);
        window.addView("TTC Disruptions", ttcDisruptions);
        window.addView("Bookmarks",
                createBookmarksTab(bookmarks, bookmarkUpdates));

        window.pack();
        window.setLocationRelativeTo(null);
        savedLocations.loadLocations();
        preferences.loadPreferences();
        transitSubscriptions.loadSubscriptions();
        bookmarks.loadBookmarks();
        ttcDisruptions.loadDisruptions();
        return window;
    }

    //SAVED LOCATIONS

    private SavedLocationsView createSavedLocationsView() {
        SavedLocationsViewModel viewModel = new SavedLocationsViewModel();
        SavedLocationsPresenter presenter =
                new SavedLocationsPresenter(viewModel);
        SavedLocationsInteractor interactor =
                new SavedLocationsInteractor(profileRepository,
                        new TorontoAddressGeocoder(), presenter);
        SavedLocationsController controller =
                new SavedLocationsController(interactor);

        return new SavedLocationsView(controller, viewModel);
    }

    //INCIDENT PREFERENCES

    private IncidentPreferencesView createIncidentPreferencesView() {
        IncidentPreferencesViewModel viewModel =
                new IncidentPreferencesViewModel();
        IncidentPreferencesPresenter presenter =
                new IncidentPreferencesPresenter(viewModel);
        IncidentPreferencesInteractor interactor =
                new IncidentPreferencesInteractor(profileRepository, presenter);
        IncidentPreferencesController controller =
                new IncidentPreferencesController(interactor);

        return new IncidentPreferencesView(controller, viewModel);
    }

    //TRANSIT SUBSCRIPTIONS

    private TransitSubscriptionsView createTransitSubscriptionsView() {
        TransitSubscriptionsPresenter presenter =
                new TransitSubscriptionsPresenter(
                        transitSubscriptionsViewModel);
        TransitSubscriptionsInteractor interactor =
                new TransitSubscriptionsInteractor(
                        profileRepository, new TtcRouteStationCatalog(),
                        presenter);
        TransitSubscriptionsController controller =
                new TransitSubscriptionsController(interactor);

        return new TransitSubscriptionsView(controller,
                transitSubscriptionsViewModel);
    }

    //BOOKMARKS & BOOKMARK UPDATES

    private BookmarksView createBookmarksView() {
        BookmarksPresenter presenter =
                new BookmarksPresenter(bookmarksViewModel,
                        ZoneId.systemDefault());
        BookmarksInteractor interactor = new BookmarksInteractor(
                profileRepository, incidentCache, Clock.systemDefaultZone(),
                presenter);
        bookmarksController = new BookmarksController(interactor);

        return new BookmarksView(bookmarksController, bookmarksViewModel);
    }

    private BookmarkUpdatesView createBookmarkUpdatesView() {
        BookmarkUpdatesViewModel viewModel = new BookmarkUpdatesViewModel();
        BookmarkUpdatesPresenter presenter =
                new BookmarkUpdatesPresenter(viewModel, ZoneId.systemDefault());
        BookmarkUpdatesInteractor interactor =
                new BookmarkUpdatesInteractor(profileRepository, incidentCache,
                        presenter);
        BookmarkUpdatesController controller =
                new BookmarkUpdatesController(interactor);

        return new BookmarkUpdatesView(controller, viewModel);
    }

    // TTC Disruptions
    private TtcDisruptionsView createTtcDisruptionsView() {
        TtcDisruptionsViewModel viewModel = new TtcDisruptionsViewModel();
        TtcDisruptionsPresenter presenter =
                new TtcDisruptionsPresenter(viewModel, ZoneId.systemDefault());
        TtcDisruptionsInteractor interactor = new TtcDisruptionsInteractor(
                incidentCache, profileRepository, new TtcAlertMatcher(),
                presenter
        );
        TtcDisruptionsController controller =
                new TtcDisruptionsController(interactor);

        return new TtcDisruptionsView(
                controller, viewModel, refreshController, refreshViewModel,
                bookmarksController, bookmarksViewModel
        );
    }

    /**
     * Puts the bookmark list on the left and the selected bookmark's updates
     * on the right.
     */
    private static JSplitPane createBookmarksTab(final BookmarksView bookmarks,
                                                 final BookmarkUpdatesView updates) {
        bookmarks.setPreferredSize(new Dimension(380, 400));
        JSplitPane split =
                new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, bookmarks, updates);
        split.setResizeWeight(0.4);
        return split;
    }

    private RoadDashboardView createRoadDashboardView(final JFrame window) {
        // Share the app's profile, incident cache, and refresh objects with
        // this tab.
        RoadDashboardViewModel viewModel = new RoadDashboardViewModel();
        RoadDashboardPresenter presenter =
                new RoadDashboardPresenter(viewModel, ZoneId.systemDefault());
        NearbyRoadRestrictionFilter filter =
                new NearbyRoadRestrictionFilter(incidentCache,
                        profileRepository);
        RoadDashboardInteractor interactor = new RoadDashboardInteractor(
                profileRepository, incidentCache, filter,
                new RoadRestrictionRanker(),
                Clock.systemUTC(), presenter);

        return new RoadDashboardView(new RoadDashboardController(interactor),
                viewModel,
                refreshController, refreshViewModel,
                sourceRecordId -> interactor.findDisplayedMatch(sourceRecordId)
                        .ifPresentOrElse(
                                match -> showRoadDetails(window, match),
                                () -> JOptionPane.showMessageDialog(
                                        window,
                                        "This road restriction is unavailable"
                                                + ".")));
    }

    private void showRoadDetails(final JFrame window,
                                 final NearbyRoadRestrictionMatch match) {
        // Create a fresh details screen for this selection. Reuse the app's
        // cache, profile repository, and existing Bookmarks controller.
        RoadRestrictionDetailsViewModel viewModel =
                new RoadRestrictionDetailsViewModel();
        RoadRestrictionDetailsPresenter presenter =
                new RoadRestrictionDetailsPresenter(viewModel,
                        ZoneId.systemDefault());
        RoadRestrictionDetailsInteractor interactor =
                new RoadRestrictionDetailsInteractor(incidentCache,
                        profileRepository, presenter);
        RoadRestrictionDetailsController controller =
                new RoadRestrictionDetailsController(interactor,
                        id -> bookmarksController.add(IncidentSource.TORONTO_ROAD.name(), id));

        var location = match.getMatchedLocation();
        new RoadRestrictionDetailsView(controller, viewModel).showDialog(
                window,
                match.getIncident().getKey().getSourceRecordId(),
                location.getId(),
                location.getLabel(),
                match.getDistanceMetres());
    }

    /**
     * Builds the shared refresh slice: fetches run on one thread per source,
     * and the refresh itself runs on a background thread so the window never
     * freezes.
     */
    private RefreshReportsController createRefreshController(
            final List<IncidentFeed> feeds) {
        RefreshReportsPresenter presenter =
                new RefreshReportsPresenter(refreshViewModel,
                        ZoneId.systemDefault());
        RefreshReportsInteractor interactor = new RefreshReportsInteractor(
                feeds, incidentCache, new ReportChangeDetector(), presenter,
                daemonPool("citywatch-fetch", Math.max(1, feeds.size())));
        return new RefreshReportsController(interactor,
                daemonPool("citywatch-refresh", 1));
    }

    /**
     * A fixed thread pool whose threads do not keep the app running after
     * the window closes.
     */
    private static ExecutorService daemonPool(final String name, final int threads) {
        return Executors.newFixedThreadPool(threads, task -> {
            Thread thread = new Thread(task, name);
            thread.setDaemon(true);
            return thread;
        });
    }

    private static Path dataFile(final String name) {
        return Path.of(System.getProperty("user.home"), ".citywatch", name);
    }
}
