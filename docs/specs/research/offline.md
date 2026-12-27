# Research: offline state (follow-up 6)

Marks: **run** = executed in this session, **read** = seen in code or a source, **assumed** = not proven.
No Gradle, no nix build and no test stack was started. The working tree had a merge in progress, so line numbers can move.

## 0. What exists today

### Stored on the device (read)

| Data                                                      | Place                                                                                           | Encrypted                    | Deleted when                                     |
| --------------------------------------------------------- | ----------------------------------------------------------------------------------------------- | ---------------------------- | ------------------------------------------------ |
| Logins, relay token                                       | `noBackupFilesDir/sealed/sessions` (`EncryptedStorage`, DataStore + `AeadSerializer`)           | yes                          | sign-out                                         |
| Tink key set                                              | `noBackupFilesDir/keys` (`KeySetFile`), AES-256-GCM, wrapped by Keystore key `dragoneye-master` | yes                          | never                                            |
| Dashboard snapshots                                       | `noBackupFilesDir/snapshots/<sha256 profile>/<sha256 uid>` (`EncryptedSnapshotStore`)           | yes, path as associated data | star removed, profile deleted                    |
| Profiles, app lock, queries, notification state, surfaces | `filesDir/settings/*.json` (`SettingsFiles`)                                                    | no                           | per store, `CascadingProfileStore` for a profile |
| Alert counts and stat values of widgets                   | `surfaces.json`, `Reading<Dated<T>>`                                                            | no, by decision (spec 10)    | profile deleted, app lock on (stats)             |

Not stored: alert list, silences, dashboard list (`KnownDashboards` is memory only), console results, targets, rules, health.
`android:allowBackup=false`, `data_extraction_rules.xml` excludes all domains, `BackupTest` guards it.

### Snapshot path (read)

- Write: `PanelExecution.run` -> `keepSnapshot` after each round with a new answer, only if `isStarred`.
  `PanelResults.snapshot` takes the results of the last 5 minutes (`SNAPSHOT_SPREAD`).
- Read: `LiveDashboardViewer.open` only when `catalog.load` fails with `StackError.isOutage` (`Unreachable`, Server 502..504).
- UI: `DashboardLoader`, `LoadedDashboard.Ready.snapshot`, `SnapshotNotice`, `KeptDashboards`, `DashboardListState.Offline`.

### Defects and gaps found (all read, none reproduced)

1. A snapshot is partial. Only panels that were visible in the last 5 minutes are in it.
   `docs/src/dashboards.md` documents this ("Only panels that were loaded have data"). The owner wants a full view.
2. A sign-out leaves the snapshots. `VaultSessions.signOut` and `SessionsWithPush.signOut` do not touch `SnapshotStore`.
   A login of another user in the same profile can then see them during an outage.
3. A changed Grafana URL of an OIDC profile: `Profile.keepsSession` keeps the session for OIDC, so no sign-out runs, and
   the snapshots of the old Grafana stay in the profile. (`StoredSession.isFor` ends the session at the next request.)
4. `DashboardSnapshot.ready()` sets `window = resolved.dashboard.window`. If the user chose another range, the offline
   view labels the data with the default range. The snapshot has `range` but not the chosen `TimeWindow`.
5. `keepSnapshot` encrypts and writes the complete file in each refresh round, also with a refresh of 5 s, and the round
   waits for it. No throttle, no size limit, no eviction, no maximum age.
6. `EncryptedSnapshotStore.list` decrypts and parses every snapshot to get title and time. `retainStarred` does it again
   after each list.
7. Freshness exists several times: `SurfaceContent.kt` (`FRESH_FOR` 30 min, clock tolerance 1 min), `AlertFeed`,
   `SilenceListViewModel.last` (no time at all), `ProfileFeed`, `DashboardLoader`/`PanelResult`, `Listing`.
8. Two outage rules: `isOutage` counts 502..504, `ReadProblem.toProblem` makes them `FAILED`, not `UNREACHABLE`.
9. All `IOException`s become `Unreachable` (`Transport.errorOf`), also when a POST was already sent. The text
   "nothing is saved" in `docs/src/alerts.md` can then be false.
10. The body of a write is not a `OneShotBody` (only `OidcServer` uses it). OkHttp 5.5.1 `RetryAndFollowUpInterceptor`
    permits a retry of such a request after a non-timeout `IOException`, if another attempt is possible. A silence can
    thus possibly be created two times.
11. `NoticeCard` is a polite live region with its complete text. An age in it that changes each minute is spoken again.

### Offline, server error, login needed (read)

- `Transport`: certificate exception -> `UntrustedCertificate`, blocked local network -> `LocalNetworkBlocked`, else `Unreachable`.
- `Answer.toFailure`: 3xx -> `RedirectedToLogin`, 403 -> `Forbidden`, 404 -> `NotFound`, else `Server(status)`.
- `SessionCredentials`: a failed renewal without network stays `Unreachable`, only a refusal ends the session. An expired
  OIDC access token thus does not sign the user out while offline.
- No `ConnectivityManager` in the app code. Only WorkManager constraints (`NetworkType.CONNECTED`) in `push:work` and
  `surface`. `ACCESS_NETWORK_STATE` is already in the merged manifests of both flavors (read in `app/build`).
- `OkHttpClient`: read timeout 30 s, connect timeout is the OkHttp default. Without "kept value first", an offline start
  can wait for this timeout before it shows a snapshot.
- App lock: `AppLockGate` does not compose the content while locked, so no screen reads a snapshot. The key set is not bound
  to an unlock, and background work reads and writes while the app is locked.

## A. Reference sources

| Source                                                                                        | Version                           | Licence       | Taken                                                                                                 |
| --------------------------------------------------------------------------------------------- | --------------------------------- | ------------- | ----------------------------------------------------------------------------------------------------- |
| Android guide `topic/architecture/data-layer/offline-first`                                   | page read 2026-12-27              | documentation | Local value first, "online-only writes", no retry for a request that is not authorized                |
| `reference/android/net/NetworkCapabilities` and "Reading network state"                       | same day                          | documentation | `VALIDATED` means internet was detected, `CAPTIVE_PORTAL` set and `VALIDATED` not set during a portal |
| `android/nowinandroid` `core/data/.../ConnectivityManagerNetworkMonitor.kt`                   | branch `main`                     | Apache-2.0    | Counter example: network with `INTERNET` = online                                                     |
| `grafana/grafana` `pkg/util/proxyutil/reverse_proxy.go`                                       | v13.4.0                           | AGPL-3.0      | Proxy gives 504 for a timeout, 502 for each other failure, without a body                             |
| `grafana/grafana` `pkg/api/ds_query.go`                                                       | v13.4.0                           | AGPL-3.0      | One failed result makes the complete answer status 400                                                |
| `grafana/grafana-prometheus-datasource` `pkg/promlib/querydata/request.go`                    | v13.3.2 (version in `.dev/stack`) | AGPL-3.0      | A failed call gives `StatusBadGateway` in the result                                                  |
| `square/okhttp` `RetryAndFollowUpInterceptor`, `EventListener`, `mockwebserver3.SocketEffect` | parent-5.5.1                      | Apache-2.0    | `requestHeadersStart`, `CloseSocket`, `Stall`                                                         |
| `robolectric` `ShadowConnectivityManager`                                                     | 4.18.1                            | MIT           | `registerDefaultNetworkCallback`, `getNetworkCallbacks`, `setNetworkCapabilities`                     |
| `sqlcipher/sqlcipher-android`                                                                 | 4.22.0 (2026-12-15)               | BSD style     | Compared only. AAR 4,120,503 bytes (run, HTTP header)                                                 |
| Room 2.8.5, Room3 3.1.0-rc01, `security-crypto` 1.1.0 (last update July 2025)                 | Maven metadata (run)              | Apache-2.0    | Compared only                                                                                         |
| `MobileNativeFoundation/Store` (Store5)                                                       | branch `main`                     | Apache-2.0    | Considered, not used. One small `Flow` class does the job without a dependency                        |

No math and no Grafana code is ported. `NOTICE.md` does not change.

Consequence for Prometheus down (read): `QueryAnswerParser` takes the highest result status, 502 -> `StackError.Server(502)`
-> `isOutage` is true for the panel. The existing rule thus fits, but nobody proved it against a stopped Prometheus.

### Storage choice

Files with Tink win: values are read and written as a whole, by profile, kind and ID. SQLCipher adds a native library, a KSP
processor (which Renovate must not merge by itself, spec 7.5), a second key and schema migrations. Field encryption leaves
titles, times and row counts visible and makes SQL useless on the content. DataStore is not used for the entries, because
it keeps each value in memory and has no directory listing. `AtomicFile` + `Aead` exist and are tested.

### Sizes (run, synthetic data in Python, JSON in the shape of the model, gzip level 6)

| Data                                | JSON    | gzip     |
| ----------------------------------- | ------- | -------- |
| 20 panels x 4 series x 300 points   | 0.7 MiB | 0.2 MiB  |
| 30 panels x 8 series x 1000 points  | 7.0 MiB | 1.9 MiB  |
| 60 panels x 20 series x 1000 points | 35 MiB  | 9.4 MiB  |
| 1,000 alerts                        | 0.7 MiB | 0.02 MiB |
| 5,000 alerts                        | 3.6 MiB | 0.1 MiB  |
| 5,000 dashboards in the list        | 0.6 MiB | 0.06 MiB |

Synthetic labels repeat a lot, so real alerts compress less. The limits (16 MiB JSON, 64 MiB total) come from this.
Tink `Aead` needs the complete content in memory, which the 16 MiB limit bounds.

## B. Implementation

### Reused unchanged

`KeySetFile`, `MasterKey`, `AtomicContent`, `CascadingProfileStore`, `TimeText`, `ErrorAction`, `RefreshBox`,
`StatusMark`, `AppLockGate`, `StarredDashboards` (refuses and takes the star back), `RemoteControl`.

### Reused with a change

- `core:surface`: `Dated`, `Reading`, `ReadProblem`, `isFreshAt` move to `core:kept`. The JSON of `surfaces.json` stays equal.
- `core:dashboard`: `PanelResults` (time per panel, no spread rule), `PanelExecution` (fill, writer), `LiveDashboardViewer.open`
  as `Flow`, `DashboardSnapshot` (window, time and range per panel), `ErrorScope.isOutage` to `core:model`.
- `core:alerts`: `Alert` and `Silence` become `@Serializable` (`InstantSerializer` exists). New `SilenceObserver`.
- `core:auth`: `OneShotBody` for each write, `EventListener` for `AnswerLost`, 502 and 504 of a write.
- `core:ui`: `ProfileFeed` on `KeptFeed`, `KeptNotice`, `DataAge`, live region of `NoticeCard` without the age.
- `feature:alerts` `AlertFeed`, `feature:silences` `SilenceListViewModel`, `feature:dashboards` list and loader.
- `app`: sign-out decorator deletes kept data and widget values first, binds `KeptOwner`.
- `core:notify` `NotificationActions`: the texts for no network and no answer.

### New

`core:kept` (JVM, only `core:model`), `EncryptedKeptStore` and `DeviceNetwork` in `core:device`, `FakeKeptStore`,
`FakeDeviceNetwork`, `KeptStoreContract`, `CuttableConnection` in `testing:stack`, the settings row, a docs page.

### Graph lines for spec 4.3

`core:kept ──▶ core:model`. `core:kept` is added to `core:alerts`, `core:dashboard`, `core:surface`, `core:ui`,
`core:device`, `app`, `feature:dashboards`, `feature:alerts`, `feature:silences`, `feature:settings`.
The graph test fails on an unused edge, so an edge that turns out unnecessary must go. `relay` gets `core:kept` only
transitively and needs no new library, so `relay-deps.json` should stay equal (assumed).

### Work packages

| No. | Content                                                                                     | Files                                                                                       | After   |
| --- | ------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------- | ------- |
| 1   | `core:kept` with types, freshness, feed, writer, contract, fake. Move out of `core:surface` | `core/kept`, `core/surface`, `testing/fakes`, `settings.gradle.kts`, spec 4.3               | -       |
| 2   | Write safety: `AnswerLost`, `OneShotBody`, texts                                            | `core/model`, `core/auth`, `core/ui` error texts, `core/notify`, `push/notifications` texts | -       |
| 3   | Proof: `CuttableConnection`, stop of real processes in the smoke test                       | `testing/stack`, `scripts/stack-test*`                                                      | -       |
| 4   | `EncryptedKeptStore`, `DeviceNetwork`, limits, old directory                                | `core/device`                                                                               | 1       |
| 5   | UI parts `DataAge`, `KeptNotice`, `ProfileFeed`                                             | `core/ui`                                                                                   | 1, 2    |
| 6   | Dashboards: snapshot model, fill, list, screens                                             | `core/dashboard`, `feature/dashboards`                                                      | 4, 5    |
| 7   | Alerts and silences: serialization, observers, feeds, screens                               | `core/alerts`, `data/alertmanager`, `feature/alerts`, `feature/silences`                    | 4, 5    |
| 8   | Sign-out, owner, settings row, app tests                                                    | `app`, `feature/settings`                                                                   | 4       |
| 9   | Docs page, images, e2e in airplane mode, spec sections 6.1 and 10                           | `docs`, `scripts/e2e.sh`                                                                    | 6, 7, 8 |

Parallel: 1, 2 and 3 first (2 and 5 both edit `core/ui`, so 5 waits). Then 4 and 5. Then 6, 7 and 8.

### Test stack

- Nothing new in `nix/stack.nix`. `process-compose` and its socket (`PC_SOCKET_PATH`) are there already.
- Stopping a process breaks each suite that runs at the same time, and `with-stack` can use a stack that the user started.
  So real stops are only the last serial step of `stack-test`, and Kotlin suites cut their own forwarder.
- The forwarder keeps the host name (`*.127.0.0.1.sslip.io`) and changes the port. TLS and SNI stay. That Caddy ignores the
  other port in the `Host` header is assumed.

## C. Risks

- Fill: more load on Prometheus for large dashboards. Bounded by one run per opening, 2 parallel, 100 panels, 15 minutes.
- "Kept value first" changes the first frame of each screen. Many screenshots and view model tests change with it.
- `AnswerLost` for 502: with a stopped Alertmanager nothing was saved, but the app can only say that it does not know.
  Grafana gives the same 502 when the connection broke after the write.
- The base specification says in section 10 that the app keeps no stat value with the app lock on. That rule is for the
  unencrypted widget file. The draft keeps encrypted alerts with the app lock on, which the owner should confirm.
- The base text "a snapshot must not hide" certificate and login errors changes: kept data is shown together with the error.
- Two specifications touch the same code: follow-up 3 (annotations in the result) and 5 (variables) both change
  `DashboardSnapshot`. The version number makes this safe, but the packages must not run in parallel.
- `loki-logs.md` says that a snapshot never has log lines. Until the logs panel type exists, the test needs a sample panel.

Not provable without a device: captive portal state and its timing, a VPN that is off, always-on VPN with a block, Doze, the
one second start, TalkBack speech, a real lost Keystore key. Robolectric only proves the reaction to a given state.
Not provable without another server: a Traefik or nginx that answers 404 or an HTML page while Grafana is down.
