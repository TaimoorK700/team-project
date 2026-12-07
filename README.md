# CityWatch

## Team Information

### Team Members
- Taimoor Khawaja
- Muhammad Mohid Khan
- Lian Lee
- Michael Chen

---

## Project Description

### Domain

CityWatch is a proposed urban safety and awareness application that helps Toronto residents, university students, and commuters understand transportation disruptions near the places they care about and on the transit services they use.

The MVP brings together two sources. The City of Toronto Road Restrictions feed provides reports about road and lane restrictions, such as closures for construction, events, or reported incidents. TTC service alerts provide information about disruptions affecting transit routes and stations.

Users can save places such as home, university, or work and choose a monitoring radius for each. The nearby dashboard displays road restrictions that fall within those radii and prioritizes them using proximity, recency, restriction type, available source-reported severity, and user preferences. The ranking represents how relevant a report is to the user’s saved places and settings.

Users can also subscribe to TTC routes and stations and see matching service alerts. They can bookmark a road restriction or TTC alert, refresh the reports, and review changes that CityWatch detects between successful refreshes.

---

## User Stories

### User Story 1 -- Manage Locations and Preferences

As a user, I want to save important locations, set a monitoring radius for each, and choose incident preferences so that CityWatch focuses on road restrictions relevant to me.

### User Story 2 -- View a Prioritized Incident Dashboard

As a user, I want to see nearby road restrictions ranked by relevance, with their sources and available times, so that I can quickly understand which disruptions might affect me.

### User Story 3 -- Monitor TTC Disruptions

As a commuter, I want to save frequently used TTC routes and stations and view matching service alerts so that I can anticipate disruptions to my commute.

### User Story 4 --  Track Incidents and Updates

As a user, I want to bookmark road restrictions and TTC alerts and review changes after a refresh so that I can follow disruptions I care about over time.

---

## Use Cases

### Use Case 1 -- Manage Saved Locations

**Related user story:** User Story 1

**Actor:** User

**Precondition:** The user has opened their local profile.

**Main flow**

1. The user opens the saved locations view and chooses to add or edit a location.
2. The user enters a label, a Toronto street address, and a monitoring radius in metres.
3. The application validates the input and looks up a new or changed address in the background. A single exact match is selected automatically.
4. The application saves the matched address and its coordinates with the label and radius in the local profile. The updated list displays the location's label and radius.

**Outcome:** The user's saved locations and monitoring radii are available to the nearby dashboard.

**Alternative flows**

- If the lookup returns candidates without a single exact match, the user chooses from a list showing the candidate addresses and their municipalities.
- If the input is invalid or the address has no matches, the application displays a message and keeps the form entries for correction.
- If the lookup fails or times out, the application keeps the form entries for retry. An edited location keeps its previous position until the change is saved.
- Editing only a label or radius reuses the stored coordinates. Older saved locations with a blank address still load and can be edited.
- The user can select and delete a saved location. The application removes it from the local profile and updates the list.

### Use Case 2 -- Update Incident Preferences

**Related user story:** User Story 1

**Actor:** User

**Precondition:** The user has opened their local profile.

**Main flow:**
1. The user opens the preferences view.
2. The user selects preferred road restriction categories, a recency filter, and ranking preferences.
3. The application saves the preferences to the local profile.
4. The nearby dashboard applies the saved preferences when loading or recalculating its results.

**Outcome:** The user can control which road restrictions appear and how the dashboard ranks them.

**Alternative flow:** The application uses default preferences for a new profile until the user saves their own selections.

### Use Case 3 -- Browse Ranked Road Restrictions

**Related user story:** User Story 2

**Actor:** User

**Precondition:** The user has at least one saved location, and road restriction reports have been loaded through Use Case 9.

**Main flow:**
1. The user opens the nearby dashboard.
2. The application compares available report coordinates with the monitoring radius of each relevant saved location.
3. The application applies the user's category preferences and recency filter.
4. The application calculates a relevance score using documented rules for proximity, recency, category preferences, and source-reported severity where available.
5. The application displays matching reports in relevance order with their sources and available times.
6. The user can narrow the results by saved location.

**Outcome:** The user can see which road restrictions are most relevant to their saved places.

**Alternative flows:**
- If the user has no saved locations, the dashboard prompts them to add one.
- If no reports match, the dashboard displays an empty result message.
- A report needs usable coordinates to qualify as nearby. Missing severity is treated as unknown.
- If a refresh fails, the dashboard labels retained road reports with their last successful retrieval time.

#### Road restriction ranking

The ranker scores the matches returned by the nearby road restriction filter. Each score component is between 0 and 1.

| Component | Scoring rule |
| --- | --- |
| Proximity | `500 / (500 + distanceInMetres)`. The score is 1 at 0 m and 0.5 at 500 m. |
| Recency | Use the source update time when available, then fall back to the reported time. The score starts at 1 and decreases linearly to 0 over seven days. Future timestamps score 1 and missing timestamps score 0. |
| Preferred category | An explicitly preferred category scores 1. Other categories and profiles with an empty preferred category list score 0 for this component. |
| Reported severity | `None` scores 0, `Low` scores 1/3, `Medium` scores 2/3, and `High` scores 1. Missing or unrecognized values stay unknown and contribute zero points. |

The total is the weighted average of the four component scores, using the profile's saved weights. Results sort by total score from highest to lowest. Equal scores sort by source name and then source record ID in ascending order.

Each ranked result retains the original match, including its saved location and distance, along with the total and individual scores.


### Use Case 4 -- Inspect a Road Restriction

**Related user story:** User Story 2

**Actor:** User

**Precondition:** The nearby dashboard displays at least one matching report.

**Main flow:**
1. The user selects a road restriction.
2. The application displays its description, affected street or segment, source, and available timestamps.
3. The application identifies the matching saved location and explains why the report appeared, such as “Within 500 m of University.”
4. The user can bookmark the report through Use Case 7.

**Outcome:** The user can understand what the source reported and why the restriction is relevant to them.

### Use Case 5 -- Manage Transit Subscriptions

**Related user story:** User Story 3

**Actor:** User

**Precondition:** The user has opened their local profile, and TTC route or station reference data is available.

**Main flow:**
1. The user opens the transit subscriptions view.
2. The user selects a TTC route or station to follow, or removes an existing subscription.
3. The application saves the change to the local profile and displays the updated subscription list.

**Outcome:** The user's subscriptions are available for matching TTC service alerts.

**Alternative flow:** If the user selects a service they already follow, the application displays the existing subscription.

### Use Case 6 -- View Matching TTC Disruptions

**Related user story:** User Story 3

**Actor:** User

**Precondition:** The user has at least one transit subscription, and TTC alert data has been loaded through Use Case 9.

**Main flow:**
1. The user opens the TTC disruptions view.
2. The application compares the user's subscriptions with the route or stop identifiers supplied by TTC alerts. For station subscriptions, the application uses associated stop identifiers where needed.
3. The application displays matching alerts.
4. The user opens an alert to review its description, source, affected service, and available effective period.
5. The user can bookmark the alert through Use Case 7.

**Outcome:** The user can identify reported disruptions affecting the TTC services they follow.

**Alternative flows:**
- If the user has no subscriptions, the application prompts them to add a route or station.
- If no alerts match, the application displays an empty result message.
- Broad service advisories can appear with a general advisory label where applicable.

### Use Case 7 -- Manage Bookmarks

**Related user story:** User Story 4

**Actor:** User

**Precondition:** The user has opened a report to bookmark or opened the bookmarks view to manage saved reports.

**Main flow:**
1. The user selects the bookmark action on a road restriction or TTC alert.
2. The application saves a reference to the report in the local profile using its source and source record ID.
3. The user can open the bookmarks view to revisit a saved report or remove its bookmark.

**Outcome:** The user can revisit reports from either source from one bookmarks view.

**Alternative flow:** If the report is already bookmarked, the application displays its saved state and keeps a single bookmark for that report.

### Use Case 8 -- Review Bookmarked Incident Updates

**Related user story:** User Story 4

**Actor:** User

**Precondition:** The user has bookmarked a report. Detecting a change requires a successful refresh and an earlier successful observation of that report.

**Main flow:**
1. The user selects a report in the bookmarks view.
2. The application displays its latest stored details and recorded changes, such as a revised description, status, or effective period.
3. The application highlights changes that the user has yet to review.
4. The application records the latest update the user reviewed.

**Outcome:** The user can see what changed in a report since their last review.

**Alternative flows:**
- If no changes have been detected, the application displays the latest stored details and indicates that there are no recorded updates.
- If a report disappears from a later complete and successful response, the application displays its last known details and labels it **No longer listed by source**.

### Use Case 9 -- Refresh Reports

**Related user story:** User Stories 2, 3, and 4

**Actor:** User

**Precondition:** At least one of the MVP data sources is configured.

**Main flow:**
1. The user requests a refresh from the dashboard or bookmarks view.
2. The application calls the configured source adapters. Each adapter retrieves reports and converts supported fields into the shared incident format.
3. The application compares each successful response with that source's previous successful snapshot, matching reports by source and source record ID.
4. The application identifies newly observed reports and records meaningful changes to existing reports.
5. The application updates the report cache used by the nearby dashboard, TTC view, and bookmarks.

**Outcome:** The app’s views use refreshed reports, and the bookmarks view can show detected changes.

**Alternative flows:**
- The first successful response from each source establishes its baseline for future comparisons.
- If a source is unavailable, the application retains its last successful data and displays the time it was retrieved.
- If one source fails and the other succeeds, the successful source can still update its results.

---

## Minimal Viable Product (MVP)

The proposed MVP would be a Java desktop application with a Swing GUI, one local user profile, and local persistence. Each team member leads one user story and the use cases that deliver it.

| Team Member | MVP Use Case |
|-------------|--------------|
| Taimoor | Use Case 1 -- Manage Saved Locations, Use Case 2 -- Update Incident Preferences |
| Mohid | Use Case 3 -- Browse Ranked Road Restrictions, Use Case 4 -- Inspect a Road Restriction |
| Lian | Use Case 5 -- Manage Transit Subscriptions, Use Case 6 -- View Matching TTC Disruptions |
| Michael | Use Case 7 -- Manage Bookmarks, Use Case 8 -- Review Bookmarked Incident Updates, Use Case 9 -- Refresh Reports |

Taimoor also leads the shared Swing application shell, navigation, and local profile storage. Mohid implements the Toronto Road Restrictions adapter, and Lian implements the TTC service alerts adapter and verifies the identifiers needed for matching. Michael leads the shared refresh process, report cache, and change detection. The team agrees on the incident model and data access interfaces early so that each use case can be developed and tested with sample reports.

The minimum working demonstration would allow a user to save a location and preferences, refresh reports, view ranked road restrictions, inspect alerts for a subscribed TTC service, bookmark a report, and review a detected change. The user can restart the application and recover their saved profile data.

---

## Entities
The following entities are proposed. Their fields and relationships may change during design.

### Entity 1 -- UserProfile
Represents the local user's saved configuration.

**Proposed attributes:** profile ID, saved locations, preferences, transit subscriptions, and bookmarks.

### Entity 2 -- SavedLocation
Represents a place the user wants to monitor.

Stores the location ID, label, matched street address, latitude, longitude, and monitoring radius in metres. The road dashboard uses the stored coordinates to calculate distances. Older saved locations may have a blank address.

### Entity 3 -- Incident

Represents a normalized report from either the Toronto Road Restrictions feed or the TTC service alerts source.

**Proposed attributes:** internal ID, source name, source record ID, source URL, category, title, description, affected street or segment where available, coordinates where available, affected transit identifiers where available, source-reported severity where available, reported time, source update time, effective period where available, last retrieved time, and source-provided status where available.

Unknown fields remain explicitly unknown. The application combines the source name and source record ID when matching reports across refreshes.

### Entity 4 -- UserPreferences

Represents how the user wants nearby road restrictions filtered and prioritized.

**Proposed attributes:** preferred categories, recency filter, and relevance-ranking settings.

### Entity 5 -- TransitSubscription
Represents a TTC service the user wants to monitor.

**Proposed attributes:** subscription ID, subscription type, route or station identifier, display name, and associated stop identifiers where needed.

### Entity 6 -- Bookmark
Represents a road restriction or TTC alert saved by the user.

**Proposed attributes:** bookmark ID, incident ID, saved time, and last reviewed update ID.

### Entity 7 -- IncidentUpdate
Represents a meaningful change observed between successful refreshes of the same source.

**Proposed attributes:** update ID, incident ID, observation time, changed fields, and previous and new values.

The application calculates a report's relevance for the current user and matching saved location. The report's source-reported severity is a separate field.

---

## API Usage

### City of Toronto Geocoding

For a new or changed saved address, `TorontoAddressGeocoder` sends an HTTPS `GET` request to the City's `findAddressCandidates` endpoint. The request sends the URL-encoded street address as `singleLine` and asks for up to ten address candidates.

The adapter reads the JSON array at `result.rows` and converts each row into a Java `Match`.

| API response field | CityWatch use |
| --- | --- |
| `ADDRESS_FULL` | Street address stored after the match is confirmed |
| `MUNICIPALITY` | Municipality displayed in the address chooser |
| `LATITUDE`, `LONGITUDE` | Coordinates stored for the road dashboard's distance filter |
| `MATCHTYPE` | A value of `MATCH` marks an exact match |

The saved locations use case selects a single exact match automatically, asks the user to choose when results are ambiguous, and displays a message when `result.rows` is empty. The adapter reports request failures, timeouts, and unusable responses as lookup errors.

- [Example request for Toronto City Hall](https://map.toronto.ca/cotgeocoder/rest/geocoder/findAddressCandidates?singleLine=100%20Queen%20St%20W&retRowLimit=10&matchAddress=1&matchIntersection=0&matchPlacename=0&matchPostalCode=0)

### City of Toronto Road Restrictions

The verified response contains a single top-level `Closure` array and has no pagination fields.

To repeat the Java request, run `java RoadFeedProbe.java` from the repository root. The probe prints the HTTP status and writes the response to `road-restrictions.json`.

| API response field | CityWatch use |
| --- | --- |
| `id` | `IncidentKey` with source `TORONTO_ROAD` and the full provider ID |
| `name`, `road` | `title` uses `name` with `road` as a fallback. `street` uses `road`. |
| `type`, `description`, `URL` | `category`, `description`, `sourceUrl` |
| `latitude`, `longitude` | `coordinates`, created when both values are present |
| `startTime`, `endTime` | Bounds of an `EffectivePeriod`, parsed as Unix milliseconds |
| `createdTime`, `lastUpdated` | `reportedAt` and `sourceUpdatedAt`, parsed as Unix milliseconds |
| `currImpact` | `severity`, using the provider's current impact text |

Missing optional values stay empty. A complete response can contain zero restrictions. Request errors and invalid responses return `FAILED`. A record that cannot be mapped or a duplicate ID returns `INCOMPLETE`. Only `COMPLETE` results carry a snapshot that refresh can use.

- [Toronto Road Restrictions v3 JSON feed](https://secure.toronto.ca/opendata/cart/road_restrictions/v3?format=json)
- [City of Toronto dataset documentation](https://open.toronto.ca/dataset/road-restrictions/)

### TTC GTFS-Realtime (GTFS-RT)

The TTC adapter would retrieve service alerts and convert them into `Incident` entities. The TTC view would compare affected route or stop identifiers with the user's subscriptions and show alert descriptions, sources, and effective periods where available. The shared refresh use case would also track changes to bookmarked TTC alerts.

The team will confirm that an accessible TTC resource supplies service alerts and the identifiers needed for matching. Station subscriptions may require reference data that maps stations to their associated stops. A GTFS-Realtime integration would use a Java parser for Protocol Buffers.

Both adapters would retain source attribution and available timestamps. They would handle retrieval and parsing so that filtering, ranking, subscription matching, and change detection can operate on the shared incident format.

- [TTC GTFS-Realtime dataset](https://open.toronto.ca/dataset/ttc-gtfs-realtime-gtfs-rt/)
- [GTFS Realtime Service Alerts](https://gtfs.org/documentation/realtime/reference/#message-alert)

---

## Design Diagrams

### UML Class Diagram

<img width="2518" height="1610" alt="bookmarks" src="https://github.com/user-attachments/assets/9317825f-1f04-4a41-bb24-cf44d9888562" />

### Sequence Diagrams

TBD

---

## How to Run

Run `org.example.citywatch.app.Main` from your IDE using Java 11 or later.
It opens one CityWatch window with tabs for Saved Locations, Incident Preferences,
Road Dashboard, TTC Disruptions, and Bookmarks. Unfinished features show placeholders.

### Registering a Feature View

`AppBuilder` constructs each feature's view, controller, interactor, presenter, and
view model. Replace the relevant placeholder in `build()` with the constructed
view using `window.addView("Feature Name", view)`. `MainWindow` handles navigation
and keeps the same view instances when switching tabs.

Pass `AppBuilder`'s existing `profileRepository` to feature interactors so all
features use the same local profile. When the report cache implementation is
available, construct one shared instance in `AppBuilder` and pass it to each
feature that needs it. Saved Locations is already wired through this builder.

---

## Notes

The application will follow Clean Architecture. A Swing view sends user actions to its controller, which passes input to the interactor through an input boundary. The interactor applies the use case logic and accesses reports or profile data through interfaces defined in the use case layer. It sends output through an output boundary to a presenter, which updates the view model used by the view.

The application entry point will connect the Swing views, controllers, interactors, presenters, and data access implementations. The road and TTC adapters will implement the same report source interface so the shared refresh use case can call both. The dashboard, TTC view, and bookmarks will read from the same report cache through their data access interfaces.

Each use case lead will write interactor tests for their work. Sample reports and in-memory data access implementations will support testing location validation, radius matching, ranking, TTC subscriptions, bookmarks, and change detection.
