# DragonEye specification

Status: accepted. Items marked **Verify** are assumptions that a test must confirm. Section 12 lists the decisions that the owner can change.

## 1. Purpose

DragonEye is an Android app that shows and operates a self-hosted Prometheus, Grafana and Alertmanager stack. No Android app found in the survey covers all three services.

## 2. Scope

### In scope

- Grafana OSS dashboards, read-only, drawn with native panels.
- Alertmanager alerts and silences, read and write.
- Prometheus query console, targets and rules.
- Login through an OpenID Connect provider, or with a Grafana user or a service account token (section 4.1).
- Push notifications through Firebase Cloud Messaging (FCM) or UnifiedPush.
- A relay service that connects Alertmanager to the push services.
- A Nix development shell and a local test stack.

### Out of scope

- Grafana Cloud.
- Dashboard editing.
- Grafana-managed alert rules. Alerts come from Alertmanager only.
- Tempo and other data sources. Loki and Wear OS are in section 13.
- iOS.

## 3. Decisions

| Topic               | Decision                                                                                                                        |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| Target              | Self-hosted Grafana OSS                                                                                                         |
| Dashboard rendering | Native Compose panels. No WebView.                                                                                              |
| Login               | Any OIDC provider, authorization code flow with PKCE, public client. A Grafana user or a service account token as alternatives. |
| Grafana API access  | JWT bearer token, accepted by Grafana `[auth.jwt]`, or the secret of the other login methods                                    |
| Prometheus access   | Through the Grafana data source proxy. Direct access is a later option.                                                         |
| Alertmanager access | Through the Grafana data source proxy. Direct access is a later option.                                                         |
| Push                | Relay service in this repository. FCM and UnifiedPush.                                                                          |
| Distribution        | APK files on GitHub releases                                                                                                    |
| Build flavors       | `full` (FCM and UnifiedPush) and `foss` (UnifiedPush only, no Google code)                                                      |
| Order of work       | Development shell, dashboards, alerts, query console, push                                                                      |

## 4. Architecture

```
Android app ──OIDC──▶ OIDC provider (Authelia in the test stack)
     │
     ├──Bearer JWT──▶ Grafana ──▶ dashboards, queries      (/api)
     │                   ├─────▶ Prometheus    (/api/datasources/proxy/uid/<uid>/api/v1)
     │                   └─────▶ Alertmanager  (/api/datasources/proxy/uid/<uid>/api/v2)
     └──Bearer JWT──▶ Relay     (device registration, alert history)

Alertmanager ──webhook──▶ Relay ──▶ FCM ──────────▶ app (full)
                               └──▶ UnifiedPush ──▶ app (full, foss)
```

The app talks to Grafana and to the relay only. Grafana forwards the Prometheus and Alertmanager calls through its data source proxy.

### 4.1 Authentication

These steps are the login with OIDC. The other login methods are at the end of this section.

1. The user enters the issuer URL of the OIDC provider. The app reads `/.well-known/openid-configuration`.
2. The app opens a Custom Tab and does the authorization code flow with PKCE. The redirect is the custom scheme `org.dr460nf1r3.dragoneye:/oauth2redirect`.
3. The provider can show a consent page. Authelia shows it at each new login. A token refresh needs no consent.
4. The app stores the refresh token encrypted with a key from the Android Keystore. A provider can rotate the refresh token at each use, as Authelia does, so the app saves the new token before it uses the new access token, and it never runs two refreshes at the same time.
5. The app sends the access token as `Authorization: Bearer` to Grafana and to the relay.
6. Grafana validates the token with `[auth.jwt]` and maps the `groups` claim to a Grafana role.
7. The relay validates the same token against the key set (JWKS) of the provider. It does not use forward-auth.

The app does not follow redirects on API calls. A reverse proxy with forward-auth answers a request that it does not accept with a redirect to the login page, and the app must read this as "not authenticated".

#### Server requirements

The test stack in `dev/stack/` is the reference configuration. `nix run .#stack-test` proves each point below.

- OIDC provider: a public client with PKCE and an access token that is a signed JWT with the audience that Grafana expects. For Authelia this means the scopes `openid offline_access profile email groups`, and `access_token_signed_response_alg: RS256`. A claims policy puts `preferred_username`, `email`, `name` and `groups` into the access token. The Grafana URL is in `audience`.
- Grafana: `[auth.jwt]` enabled, with the key set of the provider, `username_claim = preferred_username`, a `role_attribute_path` over `groups`, and `expect_claims` for `iss` and `aud`. Without the `aud` check, Grafana also accepts tokens that the provider issued for other clients.
- Grafana: a Prometheus data source and an Alertmanager data source. The profile holds their UIDs.
- The Grafana host must not be behind forward-auth, or the bearer token never reaches Grafana.

#### Roles

Grafana roles apply to all calls. A user with the Viewer role reads alerts and runs queries, but cannot create or expire a silence (HTTP 403). The app hides the write actions for a Viewer and shows the reason when the server refuses a write.

The smoke test of the test stack proves these facts for the roles Admin, Editor and Viewer on Grafana 13.4:

- All read endpoints of Prometheus and Alertmanager that the app uses answer through the data source proxy for each role.
- An Editor can create and expire a silence.
- The proxy refuses `POST /-/reload` for each role, so the app cannot reload the Prometheus configuration.
- Each role can read the full configuration (`/api/v1/status/config`, `/api/v2/status`). The server must not have secrets in these answers.
- Grafana does not set `createdBy` of a silence. The app sends the user name, but the field is not an audit trail.
- A Viewer can list the data sources, so the app can find the data source UIDs for each role.

#### Direct access

Direct access to Prometheus and Alertmanager behind forward-auth is not in the first version. The test stack shows what it needs:

- A second Authelia client, because Authelia forbids `openid` on a client with the `authelia.bearer.authz` scope. This means a second login and a second token.
- A pushed authorization request and the `form_post` response mode. Authelia cannot post to a custom scheme, so the app needs an HTTP listener on `127.0.0.1` for the redirect.
- The `resource` parameter in the request. A token with `audience` only is refused on API paths.
- Authelia access rules for roles. Without them, each user who can log in can create and delete silences and reload Prometheus.

The test stack keeps this client (`dragoneye-api`) and its checks, so the option stays proven.

**Verify**: the Custom Tab flow with the custom scheme on a real device or emulator. The test stack proves the flow with curl only.

#### Login methods

A profile has one of three login methods. OIDC is the recommended one.

The OIDC login follows the standards (OIDC Core, PKCE, RFC 8414 discovery) and is not tied to one provider. Authelia is the reference implementation: it is the only provider in the test stack, and unit tests cover the variations that Authelia does not show. A profile can set the scopes, more parameters of the authorization request, and whether Grafana gets the access token or the ID token.

| Method                | The app stores                 | Request to Grafana              | A later 401                     |
| --------------------- | ------------------------------ | ------------------------------- | ------------------------------- |
| OIDC                  | Access token and refresh token | `Authorization: Bearer` (JWT)   | One refresh, then a new request |
| User and password     | User name and password         | `Authorization: Basic`          | The session ends                |
| Service account token | The token                      | `Authorization: Bearer` (token) | The session ends                |

- The app verifies a password or a token with a call to Grafana before it stores it.
- All three are stored only in the encrypted file of `core:auth`. A password or token is never part of the profile, a log or an error message.
- A password acts with the role of its user. A service account token has a fixed role, and an action such as a silence has the name of the service account, not of a person.
- Sign-out deletes the stored secret. The app cannot revoke a password or a service account token on the server.

### 4.2 Instance profiles

A profile holds one stack:

- name
- login method. For OIDC it has the issuer URL, the client ID, the scopes, more parameters of the authorization request and the token that Grafana gets.
- Grafana URL
- UID of the Prometheus data source. The app proposes the default Prometheus data source.
- UID of the Alertmanager data source (optional)
- Relay URL (optional)

The app supports more than one profile. A feature is hidden when its data source or URL is empty.

### 4.3 Android modules

| Module               | Type    | Content                                                                                                  |
| -------------------- | ------- | -------------------------------------------------------------------------------------------------------- |
| `app`                | Android | Navigation, theme, dependency wiring, flavors                                                            |
| `core:model`         | JVM     | Profile, time range, errors, the ports for settings and the log. The alert model follows in milestone 2. |
| `core:auth`          | JVM     | The three login methods, tokens, authenticated HTTP client, the ports that `core:device` implements      |
| `core:device`        | Android | Keystore, encrypted files, profiles, snapshots, certificate trust, local network permission, Android log |
| `core:dashboard`     | JVM     | Dashboard model, template variables, links, execution of the panel queries                               |
| `core:chart`         | Android | Scales, axes, gestures and the drawing of all panels                                                     |
| `core:ui`            | Android | Theme, common components, navigation interface                                                           |
| `data:grafana`       | JVM     | Grafana API client, dashboard JSON model                                                                 |
| `data:prometheus`    | JVM     | Prometheus HTTP API client                                                                               |
| `data:alertmanager`  | JVM     | Alertmanager v2 API client                                                                               |
| `feature:dashboards` | Android | Dashboard list, dashboard screen, panels                                                                 |
| `feature:alerts`     | Android | Alert list, alert detail, silences                                                                       |
| `feature:query`      | Android | Query console, targets, rules                                                                            |
| `feature:settings`   | Android | Profiles, login, app lock, notification settings                                                         |
| `push`               | Android | Push interface, FCM source set, UnifiedPush source set                                                   |
| `testing:fakes`      | JVM     | A fake for each contract of a JVM module                                                                 |
| `testing:stack`      | JVM     | Scripted login and HTTP client for the tests against the test stack                                      |
| `lint-rules`         | JVM     | The custom detekt rules of section 8.3                                                                   |
| `architecture-tests` | JVM     | The Konsist tests of section 8.4                                                                         |
| `relay`              | JVM     | Relay service                                                                                            |

`data:alertmanager`, `feature:alerts`, `feature:query`, `push` and `relay` belong to later milestones and do not exist yet.

The modules of milestone 1 may only have these dependencies on each other:

```
app                ──▶ feature:dashboards, feature:settings, data:grafana, data:prometheus,
                       core:auth, core:dashboard, core:device, core:ui, core:model
feature:dashboards ──▶ core:dashboard, core:chart, core:auth, core:ui, core:model
feature:settings   ──▶ core:dashboard, core:auth, core:ui, core:model
core:chart         ──▶ core:dashboard, core:ui, core:model
core:device        ──▶ core:auth, core:dashboard, core:model
data:grafana       ──▶ core:auth, core:dashboard, core:model
data:prometheus    ──▶ core:auth, core:dashboard, core:model
core:auth          ──▶ core:model
core:dashboard     ──▶ core:model
```

- A contract is an interface in a JVM module, and the implementation can be in another module. The screens thus use `ProfileStore` and `AppLockSettings` from `core:model`, and only `app` depends on `core:device`.
- `core:auth`, `core:dashboard` and the `data` modules are JVM modules, so their tests can run against the test stack without an emulator.
- Tokens never leave `core:auth`. It opens an encrypted file through the port `SealedStorage`, and `core:device` implements this port without knowledge of the content.
- `testing:fakes` and `testing:stack` are only permitted in tests. The suite `stackTest` of `core:dashboard` also uses `core:auth` and the `data` modules, because it wires the real classes of the app.

### 4.4 Technology

- Kotlin, Jetpack Compose, Compose Material 3 1.5 or later (Material 3 Expressive).
- Latest stable versions of Kotlin, the Android Gradle Plugin and the Jetpack libraries. `targetSdk` 37 and `compileSdk` 37.2. Compose UI 1.13.1 needs `compileSdk` 37.1 or later.
- Kotlin coroutines and Flow. OkHttp with kotlinx.serialization. The app has no multiplatform target, so Ktor gives no benefit in the app.
- Login: `androidx.browser` for the browser step and OkHttp for the token calls. AppAuth-Android has had no release since December 2021.
- Navigation 3. DataStore for settings. Room only if a cache is necessary.
- Dependency injection: Hilt.
- Minimum SDK 36 (Android 16). Material 3 Expressive is the platform design language from this version.
- Charts: one module, `core:chart`, draws all panels on the Compose `Canvas`. It has no chart library. The panel types (time series, stat, gauge, bar gauge, state timeline) share one scale, axis and gesture model, and a library covers only the time series type. The charts use the theme colour roles and the motion scheme. The drawing logic (scales, ticks, downsampling, hit tests) is plain Kotlin with unit tests.

- Relay: Kotlin with Ktor on the JVM, so the repository has one toolchain. `core:model` is a plain Kotlin module without Android, and the relay uses its Alertmanager model.

#### Versions

Versions as of 2026-12-26, from the Maven metadata of each project. Milestone 0 proves the combination with a small build before the version catalog is fixed.

| Item                   | Version                       |
| ---------------------- | ----------------------------- |
| Android Gradle Plugin  | 9.5.3                         |
| Kotlin, Compose plugin | 2.5.0                         |
| KSP                    | 2.3.16                        |
| Compose BOM            | 2026.12.00 (Material 3 1.5.0) |
| Navigation 3           | 1.2.2                         |
| Lifecycle              | 2.11.1                        |
| Hilt                   | 2.61                          |
| OkHttp                 | 5.5.1                         |
| kotlinx.serialization  | 1.13.0                        |
| detekt                 | 2.0.0-alpha.8                 |
| ktlint                 | 2.0.0                         |
| compose-rules          | 0.7.0                         |
| Konsist                | 0.18.1                        |
| Kover                  | 0.9.11                        |
| Roborazzi              | 1.84.0                        |
| Robolectric            | 4.18.1                        |

Known conflicts:

- Hilt 2.61 fails with Kotlin 2.5.0: "Provided Metadata instance has version 2.5.0, while maximum supported version is 2.4.0". The workaround is a constraint on `org.jetbrains.kotlin:kotlin-metadata-jvm:2.5.0` for the `ksp` configuration. A build and a Robolectric test that starts the injected activity prove it.
- Kotlin 2.5.0 lists Gradle 9.8.1 and AGP 9.4.1 as the newest fully supported versions. The development shell has Gradle 9.9.4. Deprecation warnings are possible, and section 8 makes warnings errors.
- Konsist 0.18.1 embeds the Kotlin 2.4.21 compiler. New Kotlin 2.5 syntax possibly does not parse.
- Kover with AGP 9.5 and Robolectric with API 37.2 are not confirmed.

#### Material 3 Expressive in version 1.5.0

- Stable: `ButtonGroup`, the floating toolbar, the FAB menu, the wavy progress indicators, the expressive theme, `SplitButton` (`SplitButtonLayout` is deprecated).
- Experimental, behind `@ExperimentalMaterial3ExpressiveApi`: `LoadingIndicator` and `MaterialShapes`.

Experimental and alpha Expressive APIs are permitted. A component is not avoided because it is not stable.

- The opt-in for `@ExperimentalMaterial3ExpressiveApi` and `@ExperimentalMaterial3Api` is a compiler argument for all UI modules. No `@OptIn` annotation is necessary at each use.
- If a component exists only in an alpha version of Compose Material 3, the project can use that alpha version. The version is pinned, and an update is a separate commit with its screenshot tests.
- An experimental API can change. The screenshot tests of section 9 show a change in behaviour after an update.

### 4.5 Code conventions

- A ViewModel owns the screen state and exposes it as `StateFlow`. Screen composables are stateless and receive state and callbacks.
- Screen state is a sealed interface (loading, content, error). `when` over it is exhaustive.
- Composables collect state with `collectAsStateWithLifecycle`.
- Coroutines start in `viewModelScope`. `GlobalScope` is not permitted.
- Data layer functions return `Result` or a sealed error type. They do not throw across module borders.
- Models are immutable data classes.
- `!!` is not permitted outside tests.

Section 8 has the checks that enforce these conventions.

## 5. User interface

### 5.1 Design direction

DragonEye is a tool for operators, frequently used under stress. The direction is calm and precise, with expression reserved for the state that needs attention.

This direction is decided.

Each screen has at most two hero elements. Only these combine shape, motion, emphasized type and strong colour. All other elements stay quiet.

| Screen         | Hero element                                            |
| -------------- | ------------------------------------------------------- |
| Dashboard list | Starred dashboards                                      |
| Dashboard      | Stat and gauge panels. A threshold change morphs shape. |
| Alert list     | Summary of firing alerts by severity                    |
| Alert detail   | Alert state and the silence action                      |
| Query console  | The result graph                                        |

### 5.2 Rules

- **Motion**: springs from `MaterialTheme.motionScheme` only. No hardcoded `tween` and no inline spring values. Spatial specs for position, size and shape. Effects specs for colour and opacity. Fast specs for small components, default for sheets, slow for full-screen transitions.
- **Shape**: more than one shape family. Pills for chips and filters, rounded squares for the FAB, `MaterialShapes` for status marks. State changes use shape morphing, not a cross-fade.
- **Colour**: dynamic colour from the wallpaper, with a static DragonEye scheme as the alternative. Use secondary, tertiary and the surface container levels, not primary only.
- **Severity colour**: severity and threshold colours must mean the same in each theme. They use fixed roles, harmonized with the dynamic palette. Severity is never shown by colour only. It also has a shape or an icon.
- **Typography**: emphasized styles for headlines, stat values and primary actions. Baseline styles for all other text.
- **Components**: `ButtonGroup` (not `SegmentedButton`) for time range and state filters. Floating toolbar (not `BottomAppBar`) for dashboard actions. `FloatingActionButtonMenu` for create actions. `SplitButton` for "Silence" with a duration menu. `LoadingIndicator` and wavy progress indicators for loading and refresh.
- **Navigation**: three top-level destinations: Dashboards, Alerts, Query. Settings and profiles open from the top bar.
- **Adaptive layout**: by window size class. Compact has a navigation bar and one pane. Medium has a navigation rail and list-detail. Expanded has two or more dashboard columns. No fixed orientation.
- **System**: see section 5.3.

### 5.3 Platform features

Policy: DragonEye uses the latest Android features available. `compileSdk` and `targetSdk` follow the latest stable API level (37, Android 17, at the time of writing). A new platform or Jetpack feature that fits the app is adopted in the next milestone. Compatibility code exists only down to the minimum SDK.

| Feature                    | Use in DragonEye                                                                                                  |
| -------------------------- | ----------------------------------------------------------------------------------------------------------------- |
| Predictive back            | Mandatory on each transition: back to home, between screens, sheets, search, panes                                |
| Shared element transitions | Dashboard card to dashboard, alert row to alert detail, panel to full-screen panel                                |
| Edge-to-edge               | All screens, with correct insets for bars, cutouts and the keyboard                                               |
| Dynamic colour             | Default theme. Themed (monochrome) launcher icon.                                                                 |
| Splash screen API          | Animated start, no custom splash activity                                                                         |
| Haptics                    | Feedback on refresh, silence, threshold and state changes                                                         |
| Notifications              | Channels by severity, one group for each alert group, direct actions, semantic colours and `MetricStyle` (API 37) |
| App widgets (Glance)       | Firing alert count. One stat panel.                                                                               |
| Quick Settings tile        | Firing alert count, opens the alert list                                                                          |
| App shortcuts              | Starred dashboards, alerts, new silence                                                                           |
| Adaptive and desktop       | List-detail panes, foldables, desktop windows, keyboard shortcuts, pointer hover                                  |
| Per-app language           | Language selection in the system settings                                                                         |
| Baseline profile           | Fast start and smooth scroll in release builds                                                                    |

Predictive back and shared element transitions use the Navigation 3 and Compose APIs. No transition can replace the system back preview with a custom animation that ignores the gesture progress.

#### Platform rules that affect the app

- **Local network permission.** With `targetSdk` 37, access to a private address (RFC 1918, link-local, `.local` names) is blocked until the user grants `ACCESS_LOCAL_NETWORK`. The app requests it when the user adds a profile with a private address. A blocked connection ends in a timeout, so the app checks the permission before it reports that the server is not reachable.
- **Certificate transparency.** It is on by default with `targetSdk` 37, but not for a domain whose trust anchors include the user store. A profile for a server with a private certificate authority needs the user store, and this turns certificate transparency off for that connection.
- **Live Updates.** The platform guidance names alerts as an inappropriate use, so an alert notification is not a Live Update. A running acknowledgement or silence with a countdown is started by the user and can be one. This is an option for milestone 4.
- **Notification cooldown.** The system lowers the sound of repeated notifications for up to two minutes. The app updates the notification of an alert group and does not post a new one for each alert.
- **Background work.** WorkManager quotas apply also to an app in the active bucket. A permanent foreground service for polling is not possible. Push is the path for alerts that are urgent.
- **Background audio.** Playback from the background fails without a foreground service. The alert sound comes from the notification channel, not from a player in the app.
- **Predictive back.** With `targetSdk` 36 or later, `onBackPressed` is not called. The app uses only Navigation 3, `BackHandler` and `PredictiveBackHandler`, and it does not intercept back at the root.
- **Large screens.** With `targetSdk` 37, the system ignores orientation and resize restrictions and gives no opt-out.
- **Widgets.** A `RemoteViews` bitmap that is too large throws an exception with `targetSdk` 37. Widget graphs stay small.

Source: the Android 16 and Android 17 behaviour change pages, read on 2026-12-26.

### 5.4 Accessibility

- Contrast is 4.5:1 for normal text and 3:1 for large text and chart lines.
- When the system has animations removed, the app uses the standard motion scheme with no spatial movement.
- The app follows the system contrast setting.
- Touch targets are 48 x 48 dp minimum.
- Each chart has a text alternative: the series names with the last, minimum and maximum values.

## 6. Features

### 6.1 Dashboards (milestone 1)

- List and search dashboards and folders (`/api/search`).
- Show starred dashboards first.
- Load a dashboard (`/api/dashboards/uid/:uid`) and draw its rows and panels in one column.
- Run panel queries through Grafana (`/api/ds/query`), so the data source credentials stay in Grafana.
- Time range picker, refresh interval, pull to refresh.
- Template variables: query, custom, constant, interval and data source types. Multi-value and "All".
- Supported panel types: time series, stat, gauge, bar gauge, table, text, state timeline (last, if time permits).
- A panel type that is not supported shows a placeholder with the type name.
- Full-screen panel: pinch to zoom on the time axis, drag to move, a value cursor with the values of all series.
- Offline snapshot: the app keeps the last result of each starred dashboard. When the stack is not reachable, the app shows the snapshot with its age.
- From a panel, open its query in the query console.
- Units, decimals, thresholds, value mappings and legend names from the field configuration.

**Verify**: the dashboard schema versions that the target Grafana version returns. The app must read the classic JSON model. Schema v2 support depends on what the test Grafana returns.

### 6.2 Alerts (milestone 2)

- List active alerts (`/api/v2/alerts`) with grouping by label.
- Filter by state (active, silenced, inhibited), severity, receiver and label matcher.
- Alert detail: labels, annotations, start time, generator link, related silences.
- List, create, edit and expire silences (`/api/v2/silences`).
- Create a silence from an alert with the matchers filled in.
- Alertmanager status and cluster peers (`/api/v2/status`).
- From an alert, open its rule expression in the query console and its generator link.

#### Remote control

The operator must be able to act on an alert from the phone with minimum effort. This is the most important function of milestone 2.

- **Acknowledge**: a short silence (default 30 minutes) for one alert or one alert group. The silence has the user name from the OIDC token as creator and a comment that marks it as an acknowledgement. Other operators see who acknowledged.
- **Silence**: fixed durations (1 hour, 4 hours, 1 day, until a time) and a comment. One step from the alert, no matcher editing necessary.
- **Extend and expire**: from the alert, the silence list and the notification of a silence that ends soon.
- Acknowledge and silence are available from each of these places:
  - the notification, without opening the app
  - a swipe on the alert row
  - the alert detail screen
  - the group header, for all alerts of the group
- Each action shows its result and has an undo that expires the new silence.
- A silence that matches more than a set number of alerts needs a second confirmation (see section 10).
- An action without a network connection fails with a clear message. The app does not queue write actions.

**Verify**: Alertmanager has no acknowledge function of its own. The acknowledgement is a silence by convention. Check that the comment convention does not conflict with other tools that the user has.

#### Alert history

Alertmanager keeps no history. The relay stores each alert that it receives from the webhook, with the fired and resolved times.

- The app shows a timeline of fired and resolved alerts, with filters by label and time.
- The alert detail shows the earlier occurrences of the same alert.
- The relay keeps the history for a set number of days (default 30).
- Without a relay, the history screen is hidden.

### 6.3 Query console (milestone 3)

- PromQL editor with metric and label completion (`/api/v1/label/*`, `/api/v1/metadata`).
- Instant query as a table, range query as a graph.
- Query history and saved queries, stored on the device.
- Targets (`/api/v1/targets`) and rules (`/api/v1/rules`) with health and last error.
- From a rule, open its expression in the console. From a firing rule, open its alerts.

#### Stack health

One screen shows the state of the stack of the active profile:

- Grafana: version and health (`/api/health`).
- Prometheus: version, uptime, targets that are down, rules with evaluation errors, storage and configuration reload state.
- Alertmanager: version, uptime, cluster state, failed notifications by integration.
- Relay: version, last webhook received, registered devices.

The values come from the status endpoints and from the metrics that each service exports about itself.

### 6.4 Push (milestone 4)

- The app registers its push endpoint with the relay: FCM token or UnifiedPush endpoint URL.
- Alertmanager sends its webhook to the relay. The relay sends a data message to each registered device.
- The app shows a notification for each alert group. Notification channels follow severity.
- Notification actions: acknowledge, silence for one hour, open the alert.
- Quiet hours and severity rules on the device. Example: at night, only alerts with severity critical make a sound. The rules apply on the device, so the relay sends all alerts.
- Without a relay URL, the app polls Alertmanager with WorkManager. The minimum period is 15 minutes.
- The relay stores registrations and the alert history in SQLite. It holds the FCM service account key. The app holds no secret.

## 7. Development environment

Reference: the `drakeflake` repository. The same structure applies, adjusted for Android.

### 7.1 Files

```
flake.nix
.envrc                  use flake
nix/devshell.nix        Android SDK, JDK, Gradle, tools
nix/android-sdk.nix     SDK composition (platform, build tools, emulator, system image)
nix/formatter.nix       treefmt
nix/git-hooks.nix       git-hooks.nix with prek
nix/checks.nix          flake checks
nix/stack.nix           test stack
dev/stack/              configuration and fixtures for the test stack
scripts/                check-file-size.sh, dev.sh, release.sh
AGENTS.md
cliff.toml
.github/workflows/ci.yml
```

### 7.2 Development shell

`nix develop` or direnv gives:

- JDK, Gradle, Android SDK, platform tools, emulator and one system image.
- `ANDROID_HOME`, `ANDROID_SDK_ROOT` and the `aapt2` override for Gradle.
- ktlint, nixfmt, statix, deadnix, git-cliff.
- kotlin-language-server, for the KotlinSense plugin. Generated code (Hilt, serialization) shows false errors until Gradle has built the project one time.
- The git hooks, installed by the shell hook.

### 7.3 Test stack

One command starts the complete stack:

```sh
nix run .#stack
```

It starts these processes with process-compose, with all state in `.dev/`:

| Service       | Purpose                                                   |
| ------------- | --------------------------------------------------------- |
| Authelia      | OIDC provider with a file user database and fixed users   |
| Caddy         | Reverse proxy, TLS with a local certificate, forward-auth |
| Grafana       | Provisioned data sources and sample dashboards            |
| Prometheus    | Scrapes itself and node_exporter, has sample alert rules  |
| Alertmanager  | Webhook receiver that points to the relay                 |
| node_exporter | Sample metrics                                            |
| Relay         | Added in milestone 2 for the alert history, push in 4     |
| ntfy          | UnifiedPush distributor server, added in milestone 4      |

The sample rules include one alert that always fires, so the alert screens always have data.

A second command starts the emulator, installs the debug build and points it at the stack:

```sh
nix run .#emulator
```

**Verify**

- The emulator reaches the stack with correct host names and a trusted certificate. Authelia needs HTTPS and a real domain name for its cookies.
- The emulator needs KVM. The CI runner and the cloud development container possibly do not have it. The API clients must have integration tests that run against the stack without the emulator.

### 7.4 Git hooks

As in drakeflake, through git-hooks.nix with prek:

- `convco`: conventional commit messages.
- `trufflehog`: secret scan.
- `treefmt`: nixfmt, deadnix, statix, ktlint, prettier, shellcheck, shfmt, actionlint.
- `file-size`: source files stay at or under 400 lines.
- `jscpd`: duplicated code. The hook scans the complete tree and fails on each clone.

The shell hook of the development shell installs the hooks. direnv loads the shell through `.envrc`, so a contributor with direnv has the hooks after the first `cd` into the repository. A commit made without the hooks is not accepted in review.

### 7.5 Checks

`nix flake check` runs the checks that need no Gradle: formatting, file sizes, duplicated code, secrets, the Renovate configuration and the book. `gradle check` runs all checks of section 8. Section 7.6 has the pipeline.

Gradle does not run in the Nix sandbox. A lock of all Gradle dependencies for Nix must be generated again at each dependency update, and Renovate cannot do that. Gradle runs in the development shell, on a development machine and in the pipeline. Gradle dependency verification (`gradle/verification-metadata.xml`) is not used for the same reason.

### 7.6 Pipeline

The pipeline runs on GitHub Actions in the workflow `ci.yml`. The repository is private and has no budget for runners, so the workflow starts only manually until the repository is public. Until then, the commit hooks, `nix flake check`, `gradle check` and `nix run .#stack-test` on a development machine are the gate.

The final triggers are pull requests, pushes to `main` and version tags. They are in `.github/enable-triggers.patch`, and the owner applies this patch with one command. A trigger cannot read a repository variable, so the switch has to be a change of the file. The flake check `pipeline` applies the patch to a copy and runs actionlint and the rules below on the result, so the patch cannot become outdated.

One workflow runs for all events. A later job does not start if an earlier job fails.

| Job             | Content                                                                                                                                      | Runs on         |
| --------------- | -------------------------------------------------------------------------------------------------------------------------------------------- | --------------- |
| Flake check     | `nix flake check`                                                                                                                            | All events      |
| Release tag     | The tag is `versionName`, it is on `main`, the fingerprint is in the repository, the environment requires an approval                        | Tags only       |
| Gradle check    | `gradle check`: unit tests, screenshot tests, architecture tests, lint, coverage with the minimum. The Kover report and the change to `main` | All events      |
| Test stack      | `nix run .#stack-test`, then the API integration tests against the same test stack                                                           | All events      |
| Release build   | Release builds of both flavors, not signed                                                                                                   | All events      |
| End to end      | Both flavors on an emulator against the test stack                                                                                           | `main` and tags |
| Pipeline result | One result for all jobs above                                                                                                                | All events      |
| Release         | Signed APKs of both flavors, checksums, a build provenance attestation and a GitHub release                                                  | Tags only       |

Rules for all jobs:

- `Pipeline result` is the only required check. GitHub counts a skipped job as passed, so this job names the jobs that may be skipped for each event and fails for all others. Renovate waits for all checks.
- The job names are stable. The flake check `pipeline` compares them with the table in the user documentation.
- Each action is pinned to a commit digest. Each job has the minimum permissions, and only the release job can write. The flake check `pipeline` tests both.
- All tools come from the flake. The shell `ci` has no emulator and no system image, because these need about 9 GiB and only the end-to-end job uses them.
- The coverage is a part of the Gradle job, because another job would have to run all tests again. The numbers of `main` are in the cache of GitHub Actions, so the comparison needs no more permissions.

Rules for the end-to-end job:

- The emulator needs KVM. The public Linux runners have it. The job fails if KVM is missing, and it is never skipped.
- `scripts/e2e.sh` operates the app through its texts on the screen. It tests the APKs that a release signs, with a throwaway key, because only these have passed through R8. There is thus no test build that trusts the CA of the test stack. The script installs the CA as a user certificate, and the profile permits it.
- The test stack runs on the runner. `adb reverse` forwards its port to the emulator, because the host names of the test stack are `127.0.0.1`.
- The test does the login with a password, a new start of the app and a dashboard. A milestone that adds the alerts, the silences or the query console adds its step to the script. The login with OIDC is tested by the integration tests, because the script does not control the browser.
- A failed run uploads the screen recording, the logcat output and the logs of the test stack.
- As of December 2026 the job has not run with KVM. In software emulation, the script installed the CA and the APK on Android 17 and the app opened its window, but Android was too slow for the login.

Rules for release builds:

- R8 and resource shrinking are on. The APKs contain the baseline profiles of the libraries. A profile of the app needs a recording on a device and does not exist.
- Two builds of one commit give equal APKs. The encrypted dependency list that AGP adds for Google Play is off, because nobody else can read it.

Rules for the release job:

- A release starts from a tag that `scripts/release.sh` creates. The job `Release tag` refuses a tag that does not match `versionName` or that is not on `main`.
- The signing keystore and its password are secrets of a GitHub environment named `release`. Only the release job uses this environment, and the environment requires an approval. No job for a pull request can read these secrets.
- `scripts/sign-release.sh` signs the APKs of the job `Release build` with `apksigner`. Gradle has no signing configuration, so no plugin and no dependency of the build runs next to the key, and the released APKs have the content that the emulator tested.
- The keystore is PKCS12, with one password and the alias `dragoneye`. It is written to a temporary file and deleted after the signing. No step prints a secret.
- The script checks each APK with `apksigner verify` and compares the certificate fingerprint with `.github/signing-certificate.sha256`. A wrong key fails the release. The file does not exist until the owner has created the key, and each release is refused until then.
- The release notes come from git-cliff. The release has the two APKs and a file with their SHA-256 checksums.
- `versionCode` is calculated from `versionName`: major × 10000 + minor × 100 + patch. The version has one source, and a test proves the calculation. `scripts/release.sh` refuses a version that has no `versionCode` or that is not higher than the version before.

The signing key exists one time. If it is lost, users cannot update the app and must install it again. The owner of the repository creates the key, keeps a copy outside GitHub and adds the secrets. The place of the copy is a decision of the owner and is not recorded in the repository. The page `docs/src/releases.md` has the steps.

The automerge of Renovate depends on this pipeline. Until the triggers are on, a Renovate pull request has no checks that prove it.

## 8. Code quality

### 8.1 Method

- A rule that is only written in `AGENTS.md` does not hold. When the same mistake occurs two times, a check makes it impossible: first by design, then by types, then by a lint rule or an architecture test.
- The message of each check names the correction.
- One command runs all checks of the Kotlin code: `gradle check` in the development shell. There is no Gradle wrapper. CI runs the same command. The git hooks run only the fast checks of section 7.4.
- There is no baseline file. The project starts empty, so each check starts with zero findings.
- `AGENTS.md` stays under 150 lines. It is a map, not a manual.

### 8.2 Tools

| Layer           | Tool                                    | Setting                                                                                                   |
| --------------- | --------------------------------------- | --------------------------------------------------------------------------------------------------------- |
| Compiler        | Kotlin                                  | All warnings are errors. Explicit API mode in `core` and `data`.                                          |
| Format          | ktlint                                  | No disabled rules. The hook formats automatically.                                                        |
| Static analysis | detekt 2, pinned version                | All rule sets on. Zero findings permitted.                                                                |
| Compose         | compose-rules and Slack compose-lints   | All rules on                                                                                              |
| Android         | Android Lint                            | `warningsAsErrors`, `checkAllWarnings`                                                                    |
| Architecture    | Konsist tests                           | The rules of section 8.4                                                                                  |
| Duplication     | jscpd                                   | Threshold 0. Each clone fails the hook and the flake check. Import lines and dependency lines are exempt. |
| Dependencies    | dependency-analysis plugin              | An unused or wrongly declared dependency fails the build                                                  |
| Coverage        | Kover                                   | Minimum line coverage of 70 %, except in the `testing` modules.                                           |
| Custom rules    | Local detekt rule module (`lint-rules`) | The rules of section 8.3                                                                                  |

An exception to a rule is permitted only in the configuration file, with a comment that gives the reason. Known cases are Compose function names and numbers in previews.

### 8.3 Custom rules

General rules, adapted from the `kotlin-agent-guardrails` project. The rules are copied into the local rule module. The project does not depend on that plugin.

| Rule                       | Forbids                                            | Correction in the message                    |
| -------------------------- | -------------------------------------------------- | -------------------------------------------- |
| `CommentInFunctionBody`    | A comment in a function body                       | Extract a named function                     |
| `SuppressionWithoutReason` | `@Suppress` without a reason and an expiry date    | Correct the finding, or give reason and date |
| `VagueClassName`           | `*Util`, `*Helper`, `*Manager`                     | Name the responsibility                      |
| `WallClockAccess`          | `Instant.now()`, `System.currentTimeMillis()`      | Inject a `Clock`                             |
| `ConsoleOutput`            | `println`, `System.out`, direct `android.util.Log` | Use the project logger                       |

Forbidden APIs, through the detekt rules `ForbiddenMethodCall`, `ForbiddenImport` and `ForbiddenComment`:

- `Thread.sleep`, `Handler.postDelayed`, `GlobalScope`, `runBlocking` outside tests.
- `TODO`, `HACK`, `FIXME` and `workaround` comments.

Rules for DragonEye:

| Rule                 | Forbids                                               | Correction in the message          |
| -------------------- | ----------------------------------------------------- | ---------------------------------- |
| `HardcodedMotion`    | `tween(` and inline spring values                     | Use `MaterialTheme.motionScheme`   |
| `HardcodedColor`     | `Color(0x...)` outside the theme module               | Use a colour role                  |
| `HardcodedTextStyle` | `fontSize` and `TextStyle(` outside the theme module  | Use `MaterialTheme.typography`     |
| `NotNullAssertion`   | `!!` outside tests                                    | Use a safe call or a typed error   |
| `DeprecatedM3`       | `SegmentedButton`, `BottomAppBar`                     | Use the Expressive replacement     |
| `TokenInLog`         | A token or `Authorization` value passed to the logger | Log the token state, not its value |

Limits:

- A source file has 400 lines maximum.
- A function has 60 lines maximum. Composables have the same limit.
- Cyclomatic complexity is 12 maximum.
- A function has six parameters maximum. Composables are exempt, because hoisted state needs parameters.
- Exceptions are not swallowed. `catch (e: Exception)` is not permitted outside the module border functions.
- A swallowed `CancellationException` is an error.

### 8.4 Architecture tests

- A `feature` module does not depend on another `feature` module.
- A `data` module does not depend on Compose or on a `feature` module.
- `core:model` depends on no Android class.
- A ViewModel does not hold a `Context`, a `View` or a composable type.
- Only `core:auth` reads or writes tokens, and it has no public token. Only `core:auth` and `core:device` use the encrypted storage.
- Only `data` modules and `core:auth` use the HTTP client.
- `testing:stack` is exempt from the two rules above, because its login must not depend on the login that it tests.
- The app does not depend on a `testing` module.
- The packages `math` and `format` of `core:chart` use neither Compose nor Android.
- Each ViewModel and each parser has a test file.
- Each screen composable has a preview and a screenshot test.
- `NOTICE.md` lists each ported file under its licence (section 9.5).

### 8.5 Risks

- detekt 2 is an alpha version. Its rule names and configuration keys can change. The version is pinned and an update is a separate commit.
- No source gives measurements that these settings decrease bad code. The method is an agreed practice, not a proven one.
- `TokenInLog` and the rule for token access also match names, such as `accessToken` or the text `"Authorization"`. A token in a variable with another name is not found.
- The custom rules match names, not resolved types. A rule can thus miss an aliased import.

## 9. Test strategy

| Level       | Tool                            | Target                                       |
| ----------- | ------------------------------- | -------------------------------------------- |
| Unit        | JUnit, Turbine, MockWebServer   | Parsers, variable interpolation, view models |
| Integration | JUnit against the test stack    | API clients, OIDC flow with a scripted login |
| Screenshot  | Roborazzi with Robolectric      | Panels, light and dark, compact and expanded |
| End to end  | Emulator against the test stack | Login, open dashboard, create silence        |

### 9.1 Rules

- Work is test-driven. The test exists before the code and fails first for the correct reason.
- Code is never accepted as proof that something works. Proof is a test that ran, with its output. This applies also to configuration, Nix files and the test stack.
- Coverage stays high, but a test must have value. A test has value when it can fail for a defect that a user or an operator can meet.
- No tests that only repeat the code: getters, data class fields, constants, mocks that return what the test gave them.
- A defect gets a test that reproduces it before the correction.
- A user-visible feature is done only when it has tests at the unit level and one higher level, and when its screenshots are examined.
- A test is not skipped, disabled or weakened to make a check pass.

### 9.2 Reviews

Work from a subagent or a contributor is accepted only when all of these are true. If one is false, the work goes back.

- The reviewer ran the tests and read each changed file.
- The work obeys sections 4.5 and 8, without new exceptions.
- Each module has one responsibility, and no code is duplicated across modules.
- The change contains only what the task needs.

### 9.3 Documentation

- User documentation is an mdBook project in `docs/`. The pages are in `docs/src/` and `SUMMARY.md` lists each page.
- A user-visible feature is not done without a user docs page. The page describes what the feature does, how to use it, its limits and what to do when it fails.
- The docs describe only what exists. A planned feature has no page.
- Before an agent writes or edits documentation prose, it must invoke the `technical-voice:technical-voice` skill. This applies to `README.md`, `AGENTS.md` and all files in `docs/`.
- A flake check builds the book. A broken link in `SUMMARY.md` fails the check.

### 9.4 Skills

An agent must invoke the matching skill with the Skill tool before it starts the work. A skill that was loaded earlier in the same session counts.

| Work                                                                | Skill                                        |
| ------------------------------------------------------------------- | -------------------------------------------- |
| A screen, a composable, a theme, motion, or any other Android UI    | `mobile-design-skills:mobile-design-android` |
| Kotlin code for the app or the relay                                | `kotlinsense:kotlin-android-patterns`        |
| An error or warning from the Kotlin language server or the compiler | `kotlinsense:kotlin-diagnostics`             |
| Documentation prose (see section 9.3)                               | `technical-voice:technical-voice`            |

- Where a skill and this specification disagree, the specification wins. The agent reports the conflict.
- A subagent does not inherit the skills of the agent that started it. The brief of each subagent names the skills that it must invoke.
- The report of a subagent names the skills that it invoked. A report without this is not accepted.

### 9.5 Grafana as the reference

The app must behave like Grafana. Chart math, drawing logic, value formats, variables and the supported panel options are thus not designed from scratch. The source of the Grafana version of the test stack and of uPlot is the reference.

- Grafana and uPlot code can be ported to Kotlin. A ported declaration names its origin and the licence of the origin in its KDoc, and `NOTICE.md` lists the ported files. The upstream tests are ported with the code.
- Grafana has two licences: Apache-2.0 for `packages/grafana-data`, `packages/grafana-ui`, `packages/grafana-runtime` and `kinds`, and AGPL-3.0-only for all other code. uPlot is MIT. A file with code that is ported from an AGPL part stays under AGPL-3.0-only, and such code is kept in files of its own. The app as a whole is thus distributed under the terms of the AGPL-3.0.
- For each panel type, the user documentation lists the Grafana options that the app supports. An option that changes the meaning of a value is not dropped silently.
- The look stays Material 3 Expressive. Grafana is the reference for what a value means and where a line goes, not for style.

## 10. Security

- Tokens and passwords are encrypted at rest with an Android Keystore key. They are not written to logs.
- Android makes no backup of the app and copies none of its files to a new phone, because the app stores credentials and the key of the encrypted files never leaves the phone.
- The app does not check the signature of the ID token. It comes directly from the token endpoint over TLS, for which OIDC Core permits this. The app checks the issuer, the audience, the nonce and the expiry time.
- HTTPS only. Cleartext is permitted only in debug builds for the test stack.
- User-installed certificate authorities are trusted only when the user enables this in the profile.
- A push message is a wake-up message. It has only the fingerprints of the changed alerts, and no labels or annotations, so FCM and a UnifiedPush distributor do not see alert content. The app then gets the alerts from Alertmanager with its own token and builds the notification.
- The relay accepts the Alertmanager webhook only with a shared secret.
- App lock: optional biometric or device credential lock when the app opens. Offline snapshots are not shown before unlock.
- Write confirmation: a silence that matches more than a set number of alerts (default 10) needs a second confirmation. With the app lock on, this confirmation is biometric.
- Notification actions that write (acknowledge, silence) work on the lock screen only if the user enables this.

## 11. Milestones

| No. | Result                                                                                                                                                  |
| --- | ------------------------------------------------------------------------------------------------------------------------------------------------------- |
| 0   | Flake, development shell, git hooks, CI, test stack, all checks of section 8, empty app that builds both flavors                                        |
| 1   | Profiles, login, app lock, dashboards with native panels, full-screen panel, snapshots                                                                  |
| 2   | Alerts, silences, acknowledge, remote control actions, relay with alert history                                                                         |
| 3   | Query console, targets, rules, stack health, links between the three services                                                                           |
| 4   | FCM, UnifiedPush, background polling, notification actions, quiet hours                                                                                 |
| 5   | Pipeline of section 7.6: tests, coverage, end-to-end tests, builds and signed releases. The final triggers and the signing key need a public repository |

## 12. Decisions that the owner can change

The owner was not available for these items, so each has the option with the better structure and the lower maintenance cost.

1. Charts: custom drawing in `core:chart`, no chart library (section 4.4).
2. Design direction: calm and precise (section 5.1).
3. Relay: Kotlin with Ktor (section 4.4).
4. Gradle does not run in the Nix sandbox (section 7.5).
5. Push payload: wake-up only (section 10).
6. License: GPL-3.0-or-later for the files of the project, the same as the other projects of the owner. The app as a whole is under the AGPL-3.0 (section 9.5).
7. Minimum line coverage: 70 % (section 8.2).
8. `versionCode` is calculated from `versionName`, not from the number of commits or of the workflow run, so a build on any machine has the same number (section 7.6).
9. Notification actions that write are off on the lock screen by default (section 10).
10. Signing: `apksigner` in the release job, not Gradle (section 7.6).
11. Triggers of the pipeline: a patch that the owner applies (section 7.6).
12. Renovate does not merge the `flake.lock` refresh or breaking updates automatically.

One item stays with the owner: the signing key and the place of its copy (section 7.6).

## 13. Later

These items are not planned. The design must not prevent them.

- Loki logs, Grafana Explore links, Wear OS tile.
- Grafana annotations and alert state changes on time series panels.
- Critical alerts that bypass Do Not Disturb, with the system permission for this.
