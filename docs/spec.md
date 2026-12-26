# DragonEye specification

Status: draft. Items marked **Open** need a decision. Items marked **Verify** are assumptions that the test environment must confirm.

## 1. Purpose

DragonEye is an Android app that shows and operates a self-hosted Prometheus, Grafana and Alertmanager stack. No Android app found in the survey covers all three services.

## 2. Scope

### In scope

- Grafana OSS dashboards, read-only, drawn with native panels.
- Alertmanager alerts and silences, read and write.
- Prometheus query console, targets and rules.
- Login through Authelia with OpenID Connect.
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

| Topic               | Decision                                                                    |
| ------------------- | --------------------------------------------------------------------------- |
| Target              | Self-hosted Grafana OSS                                                     |
| Dashboard rendering | Native Compose panels. No WebView.                                          |
| Login               | Authelia OIDC, authorization code flow with PKCE, public client             |
| Grafana API access  | JWT bearer token, accepted by Grafana `[auth.jwt]`                          |
| Prometheus access   | Direct URL, behind the reverse proxy                                        |
| Alertmanager access | Direct URL, behind the reverse proxy                                        |
| Push                | Relay service in this repository. FCM and UnifiedPush.                      |
| Distribution        | APK files on GitHub releases                                                |
| Build flavors       | `full` (FCM and UnifiedPush) and `foss` (UnifiedPush only, no Google code)  |
| Order of work       | Development shell, dashboards, alerts, query console, push                  |

## 4. Architecture

```
Android app ──OIDC──▶ Authelia
     │
     ├──Bearer JWT──▶ reverse proxy ──▶ Grafana       (/api)
     ├──Bearer JWT──▶ reverse proxy ──▶ Prometheus    (/api/v1)
     ├──Bearer JWT──▶ reverse proxy ──▶ Alertmanager  (/api/v2)
     └──Bearer JWT──▶ reverse proxy ──▶ Relay         (device registration)

Alertmanager ──webhook──▶ Relay ──▶ FCM ──────────▶ app (full)
                               └──▶ UnifiedPush ──▶ app (full, foss)
```

### 4.1 Authentication

1. The user enters the Authelia issuer URL. The app reads `/.well-known/openid-configuration`.
2. The app opens a Custom Tab and does the authorization code flow with PKCE. The redirect is an app link or a custom scheme.
3. The app stores the refresh token encrypted with a key from the Android Keystore.
4. The app sends the access token as `Authorization: Bearer` to all services.
5. Grafana validates the token against the Authelia JWKS (`[auth.jwt]`) and maps a claim to the Grafana user and role.
6. For Prometheus, Alertmanager and the relay, the reverse proxy asks Authelia to validate the token (forward-auth).

**Verify**

- Authelia can issue JWT access tokens for a public client.
- Authelia forward-auth accepts an OIDC bearer token for the Prometheus and Alertmanager hosts.
- One token with more than one audience is sufficient for all four services.

If a check fails, the fallback for that service is a per-service static token that the user enters in the profile.

### 4.2 Instance profiles

A profile holds one stack:

- name
- OIDC issuer URL and client ID
- Grafana URL
- Prometheus URL (optional)
- Alertmanager URL (optional)
- Relay URL (optional)

The app supports more than one profile. A feature is hidden when its URL is empty.

### 4.3 Android modules

| Module                 | Content                                                |
| ---------------------- | ------------------------------------------------------ |
| `app`                  | Navigation, theme, dependency wiring, flavors          |
| `core:auth`            | OIDC flow, token storage, authenticated HTTP client    |
| `core:model`           | Profile, time range, series, shared types              |
| `core:ui`              | Theme, common components, chart components             |
| `data:grafana`         | Grafana API client, dashboard JSON model               |
| `data:prometheus`      | Prometheus HTTP API client                             |
| `data:alertmanager`    | Alertmanager v2 API client                             |
| `feature:dashboards`   | Dashboard list, dashboard screen, panels               |
| `feature:alerts`       | Alert list, alert detail, silences                     |
| `feature:query`        | Query console, targets, rules                          |
| `feature:settings`     | Profiles, login, notification settings                 |
| `push`                 | Push interface, FCM source set, UnifiedPush source set |
| `relay`                | Relay service (not an Android module)                  |

### 4.4 Technology

- Kotlin, Jetpack Compose, Compose Material 3 1.5 or later (Material 3 Expressive).
- Latest stable versions of Kotlin, the Android Gradle Plugin and the Jetpack libraries. `compileSdk` and `targetSdk` 37.
- Kotlin coroutines and Flow. Ktor client or OkHttp with kotlinx.serialization.
- Navigation 3. DataStore for settings. Room only if a cache is necessary.
- Dependency injection: Hilt.
- Minimum SDK 36 (Android 16). Material 3 Expressive is the platform design language from this version. **Open**: confirm the number.
- Chart library: **Open**. Candidates are Vico and custom Canvas drawing. The first milestone decides this with a prototype. The charts must use the theme colour roles and the motion scheme.

**Verify**: Compose Material 3 1.5.0 has all Expressive components in section 5 as stable API. If one is missing, that component uses the alpha track behind an opt-in annotation.

### 4.5 Code conventions

- A ViewModel owns the screen state and exposes it as `StateFlow`. Screen composables are stateless and receive state and callbacks.
- Screen state is a sealed interface (loading, content, error). `when` over it is exhaustive.
- Composables collect state with `collectAsStateWithLifecycle`.
- Coroutines start in `viewModelScope`. `GlobalScope` is not permitted.
- Data layer functions return `Result` or a sealed error type. They do not throw across module borders.
- Models are immutable data classes.
- `!!` is not permitted outside tests.

Section 8 has the checks that enforce these conventions.
- Relay language: **Open**. Proposal: Kotlin with Ktor, so the repository has one toolchain and the relay shares the Alertmanager model.

## 5. User interface

### 5.1 Design direction

DragonEye is a tool for operators, frequently used under stress. The direction is calm and precise, with expression reserved for the state that needs attention.

**Open**: confirm this direction.

Each screen has at most two hero elements. Only these combine shape, motion, emphasized type and strong colour. All other elements stay quiet.

| Screen         | Hero element                                              |
| -------------- | --------------------------------------------------------- |
| Dashboard list | Starred dashboards                                        |
| Dashboard      | Stat and gauge panels. A threshold change morphs shape.   |
| Alert list     | Summary of firing alerts by severity                      |
| Alert detail   | Alert state and the silence action                        |
| Query console  | The result graph                                          |

### 5.2 Rules

- **Motion**: springs from `MaterialTheme.motionScheme` only. No hardcoded `tween` and no inline spring values. Spatial specs for position, size and shape. Effects specs for colour and opacity. Fast specs for small components, default for sheets, slow for full-screen transitions.
- **Shape**: more than one shape family. Pills for chips and filters, rounded squares for the FAB, `MaterialShapes` for status marks. State changes use shape morphing, not a cross-fade.
- **Colour**: dynamic colour from the wallpaper, with a static DragonEye scheme as the alternative. Use secondary, tertiary and the surface container levels, not primary only.
- **Severity colour**: severity and threshold colours must mean the same in each theme. They use fixed roles, harmonized with the dynamic palette. Severity is never shown by colour only. It also has a shape or an icon.
- **Typography**: emphasized styles for headlines, stat values and primary actions. Baseline styles for all other text.
- **Components**: `ButtonGroup` (not `SegmentedButton`) for time range and state filters. Floating toolbar (not `BottomAppBar`) for dashboard actions. `FloatingActionButtonMenu` for create actions. `SplitButtonLayout` for "Silence" with a duration menu. `LoadingIndicator` and wavy progress indicators for loading and refresh.
- **Navigation**: three top-level destinations: Dashboards, Alerts, Query. Settings and profiles open from the top bar.
- **Adaptive layout**: by window size class. Compact has a navigation bar and one pane. Medium has a navigation rail and list-detail. Expanded has two or more dashboard columns. No fixed orientation.
- **System**: see section 5.3.

### 5.3 Platform features

Policy: DragonEye uses the latest Android features available. `compileSdk` and `targetSdk` follow the latest stable API level (37, Android 17, at the time of writing). A new platform or Jetpack feature that fits the app is adopted in the next milestone. Compatibility code exists only down to the minimum SDK.

| Feature                    | Use in DragonEye                                                                   |
| -------------------------- | ---------------------------------------------------------------------------------- |
| Predictive back            | Mandatory on each transition: back to home, between screens, sheets, search, panes |
| Shared element transitions | Dashboard card to dashboard, alert row to alert detail, panel to full-screen panel |
| Edge-to-edge               | All screens, with correct insets for bars, cutouts and the keyboard                |
| Dynamic colour             | Default theme. Themed (monochrome) launcher icon.                                  |
| Splash screen API          | Animated start, no custom splash activity                                          |
| Haptics                    | Feedback on refresh, silence, threshold and state changes                          |
| Notifications              | Channels by severity, grouped alerts, direct actions. Live Updates for a firing critical alert. |
| App widgets (Glance)       | Firing alert count. One stat panel.                                                |
| Quick Settings tile        | Firing alert count, opens the alert list                                           |
| App shortcuts              | Starred dashboards, alerts, new silence                                            |
| Adaptive and desktop       | List-detail panes, foldables, desktop windows, keyboard shortcuts, pointer hover   |
| Per-app language           | Language selection in the system settings                                          |
| Baseline profile           | Fast start and smooth scroll in release builds                                     |

Predictive back and shared element transitions use the Navigation 3 and Compose APIs. No transition can replace the system back preview with a custom animation that ignores the gesture progress.

**Verify**

- The platform rules permit Live Updates for alert notifications.
- The effect of the Android 17 target behaviour (certificate transparency by default, Encrypted Client Hello) on servers with a private certificate authority.
- The full Android 17 feature list, read from the official pages when milestone 0 starts.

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
- ktlint, detekt, nixfmt, statix, deadnix, git-cliff.
- kotlin-language-server, for the KotlinSense plugin. Generated code (Hilt, serialization) shows false errors until Gradle has built the project one time.
- The git hooks, installed by the shell hook.

### 7.3 Test stack

One command starts the complete stack:

```sh
nix run .#stack
```

It starts these processes with process-compose, with all state in `.dev/`:

| Service       | Purpose                                                    |
| ------------- | ---------------------------------------------------------- |
| Authelia      | OIDC provider with a file user database and fixed users    |
| Caddy         | Reverse proxy, TLS with a local certificate, forward-auth  |
| Grafana       | Provisioned data sources and sample dashboards             |
| Prometheus    | Scrapes itself and node_exporter, has sample alert rules   |
| Alertmanager  | Webhook receiver that points to the relay                  |
| node_exporter | Sample metrics                                             |
| Relay         | Added in milestone 2 for the alert history, push in 4      |
| ntfy          | UnifiedPush distributor server, added in milestone 4       |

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
- `detekt`: static analysis for Kotlin, with the rules of section 8.
- `file-size`: source files stay at or under 400 lines.

### 7.5 Checks

`nix flake check` runs formatting, detekt, the file size check and the unit tests. `./gradlew check` runs all checks of section 8. CI runs `nix flake check`, builds both flavors and runs the API integration tests against the test stack.

**Open**: how Gradle dependencies are made available in the Nix sandbox (gradle2nix, the nixpkgs `gradle.fetchDeps` mechanism, or checks outside the sandbox in CI only).

## 8. Code quality

### 8.1 Method

- A rule that is only written in `AGENTS.md` does not hold. When the same mistake occurs two times, a check makes it impossible: first by design, then by types, then by a lint rule or an architecture test.
- The message of each check names the correction.
- One command runs all checks: `./gradlew check`. The git hooks and CI run the same command.
- There is no baseline file. The project starts empty, so each check starts with zero findings.
- `AGENTS.md` stays under 150 lines. It is a map, not a manual.

### 8.2 Tools

| Layer           | Tool                                    | Setting                                                             |
| --------------- | --------------------------------------- | ------------------------------------------------------------------- |
| Compiler        | Kotlin                                  | All warnings are errors. Explicit API mode in `core` and `data`.    |
| Format          | ktlint                                  | No disabled rules. The hook formats automatically.                  |
| Static analysis | detekt 2, pinned version                | All rule sets on. Zero findings permitted.                          |
| Compose         | compose-rules and Slack compose-lints   | All rules on                                                        |
| Android         | Android Lint                            | `warningsAsErrors`, `checkAllWarnings`                              |
| Architecture    | Konsist tests                           | The rules of section 8.4                                            |
| Dependencies    | dependency-analysis plugin              | An unused or wrongly declared dependency fails the build            |
| Coverage        | Kover                                   | Minimum line coverage. **Open**: 70 % is proposed.                  |
| Custom rules    | Local detekt rule module (`lint-rules`) | The rules of section 8.3                                            |

An exception to a rule is permitted only in the configuration file, with a comment that gives the reason. Known cases are Compose function names and numbers in previews.

### 8.3 Custom rules

General rules, adapted from the `kotlin-agent-guardrails` project. The rules are copied into the local rule module. The project does not depend on that plugin.

| Rule                         | Forbids                                               | Correction in the message                        |
| ---------------------------- | ----------------------------------------------------- | ------------------------------------------------ |
| `CommentInFunctionBody`      | A comment in a function body                          | Extract a named function                         |
| `SuppressionWithoutReason`   | `@Suppress` without a reason and an expiry date       | Correct the finding, or give reason and date     |
| `VagueClassName`             | `*Util`, `*Helper`, `*Manager`                        | Name the responsibility                          |
| `WallClockAccess`            | `Instant.now()`, `System.currentTimeMillis()`         | Inject a `Clock`                                 |
| `ConsoleOutput`              | `println`, `System.out`, direct `android.util.Log`    | Use the project logger                           |

Forbidden APIs, through the detekt rules `ForbiddenMethodCall`, `ForbiddenImport` and `ForbiddenComment`:

- `Thread.sleep`, `Handler.postDelayed`, `GlobalScope`, `runBlocking` outside tests.
- `TODO`, `HACK`, `FIXME` and `workaround` comments.

Rules for DragonEye:

| Rule                 | Forbids                                                             | Correction in the message               |
| -------------------- | ------------------------------------------------------------------- | --------------------------------------- |
| `HardcodedMotion`    | `tween(` and inline spring values                                   | Use `MaterialTheme.motionScheme`        |
| `HardcodedColor`     | `Color(0x...)` outside the theme module                             | Use a colour role                       |
| `HardcodedTextStyle` | `fontSize` and `TextStyle(` outside the theme module                | Use `MaterialTheme.typography`          |
| `NotNullAssertion`   | `!!` outside tests                                                  | Use a safe call or a typed error        |
| `DeprecatedM3`       | `SegmentedButton`, `BottomAppBar`                                   | Use the Expressive replacement          |
| `TokenInLog`         | A token or `Authorization` value passed to the logger               | Log the token state, not its value      |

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
- Only `core:auth` reads or writes tokens.
- Only `data` modules use the HTTP client.
- Each ViewModel and each parser has a test file.
- Each screen composable has a preview and a screenshot test.

### 8.5 Risks

- detekt 2 is an alpha version. Its rule names and configuration keys can change. The version is pinned and an update is a separate commit.
- No source gives measurements that these settings decrease bad code. The method is an agreed practice, not a proven one.
- The settings are not tested with Compose. More exceptions are possible.

## 9. Test strategy

| Level       | Tool                                  | Target                                        |
| ----------- | ------------------------------------- | --------------------------------------------- |
| Unit        | JUnit, Turbine                        | Parsers, variable interpolation, view models  |
| Integration | JUnit against the test stack          | API clients, OIDC flow with a scripted login  |
| Screenshot  | Compose preview screenshot tests      | Panels, light and dark, compact and expanded  |
| End to end  | Emulator against the test stack       | Login, open dashboard, create silence         |

A user-visible feature is done only when it has tests at the unit level and one higher level, and when its screenshots are examined.

## 10. Security

- Tokens are encrypted at rest with an Android Keystore key. They are not written to logs.
- HTTPS only. Cleartext is permitted only in debug builds for the test stack.
- User-installed certificate authorities are trusted only when the user enables this in the profile.
- Push payloads contain alert labels and annotations. **Open**: send the full payload, or send only a wake-up message and let the app fetch the alerts.
- The relay accepts the Alertmanager webhook only with a shared secret.
- App lock: optional biometric or device credential lock when the app opens. Offline snapshots are not shown before unlock.
- Write confirmation: a silence that matches more than a set number of alerts (default 10) needs a second confirmation. With the app lock on, this confirmation is biometric.
- Notification actions that write (acknowledge, silence) work on the lock screen only if the user enables this.

## 11. Milestones

| No. | Result                                                                                   |
| --- | ---------------------------------------------------------------------------------------- |
| 0   | Flake, development shell, git hooks, CI, test stack, all checks of section 8, empty app that builds both flavors |
| 1   | Profiles, OIDC login, app lock, dashboards with native panels, full-screen panel, snapshots |
| 2   | Alerts, silences, acknowledge, remote control actions, relay with alert history          |
| 3   | Query console, targets, rules, stack health, links between the three services            |
| 4   | FCM, UnifiedPush, background polling, notification actions, quiet hours                  |

## 12. Open items

1. Minimum SDK: 36 is proposed.
2. Chart library: Vico or custom Canvas.
3. Design direction: calm and precise is proposed.
4. Relay language: Kotlin with Ktor is proposed.
5. Gradle dependencies in the Nix sandbox.
6. Push payload: full content or wake-up only.
7. Application ID: `org.dr460nf1r3.dragoneye` is proposed.
8. License.
9. Minimum line coverage: 70 % is proposed.

## 13. Later

These items are not planned. The design must not prevent them.

- Loki logs, Grafana Explore links, Wear OS tile.
- Grafana annotations and alert state changes on time series panels.
- Critical alerts that bypass Do Not Disturb, with the system permission for this.
