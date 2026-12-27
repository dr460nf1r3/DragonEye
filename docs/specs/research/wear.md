# Wear OS follow-up: reference sources and implementation

As of 2026-12-27. Legend: **[read]** = read in the code or a primary source today, **[ran]** = a command showed it,
**[assumed]** = not proven. No Gradle build ran, no file of the repository changed. No Wear code was compiled, so every
statement on "works together" (Robolectric 4.18.1 + Wear Compose, tile rendering, detekt/lint/dependency analysis) is assumed.

## 0. Result

The feature fits the architecture. Most of the phone side exists: `AlertObserver` is the hook for the data and
`NotificationActions` is the executor. The draft needs these corrections before work starts:

| No. | Draft                                                            | Problem                                                                                                                                                                                                             | Correction                                                                                 |
| --- | ---------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------ |
| 1   | §3 "writes after each refresh (`RefreshScope`)"                  | `RefreshScope` only says which alerts may be shown as new. It has no alert data.                                                                                                                                    | Hook: a new `@IntoSet AlertObserver`, as `SurfaceModule.alertObserver`.                    |
| 2   | §3                                                               | Nothing refreshes for a watch alone. `SurfaceFollower` repeats work only if `SurfaceState.isUsed` (widget or tile). A profile with a relay never polls. `RefreshWorker` does nothing with `PushChoice.OFF`.         | Add `hasWatch` to `SurfaceState`, and count it in `isUsed` and `alertProfiles`.            |
| 3   | §3 stale after 15 min "as on the widgets"                        | Widgets use 30 min (`FRESH_FOR`; spec §5.3 and §12.18), because the refresh period is 15 min. With 15 min the mark flickers in each period.                                                                         | 30 min.                                                                                    |
| 4   | §3 state "acknowledged or silenced"                              | `Alert` has only `silencedBy` IDs. "Acknowledged" needs a second request (`SilenceControl.silences`, `Silence.isAcknowledgement`).                                                                                  | v1: one state "Silenced", or pay the request. Owner decision.                              |
| 5   | §4 "silence default of the phone settings"                       | No such setting. `NotificationAction` has `ACKNOWLEDGE` (30 min) and `SILENCE_ONE_HOUR`.                                                                                                                            | Fixed 1 hour.                                                                              |
| 6   | §6 "code path of the notification actions (`ConfirmationGuard`)" | `NotificationActions` builds `RemoteControl` **without** a guard. A silence over 10 alerts gives `ActionResult.OpenApp`. `ConfirmationGuard` needs a prompt on the phone screen, so it can never pass from a watch. | Reuse `NotificationActions`. Map `OpenApp` to "Confirm on the phone".                      |
| 7   | §6 only the app lock counts                                      | The existing rule is `NotificationRules.needsUnlock` = app lock on **or** lock screen actions off (default off), checked when the phone is locked. A phone in a pocket is locked.                                   | Decide the rule for a locked phone explicitly (3.4).                                       |
| 8   | §6 "which Wear OS guarantees for a watch with a lock"            | Nothing forces a lock on the watch, and the phone cannot see it.                                                                                                                                                    | The watch checks `KeyguardManager.isDeviceSecure` and `isDeviceLocked` before it sends.    |
| 9   | §7 bridged notifications "with their actions"                    | With the default rule a bridged action on a locked phone ends in the "locked" result (`ActionPermission.isRefused`).                                                                                                | State this limit. That Wear forwards the action is assumed.                                |
| 10  | §2 `wear:link` "on both sides"                                   | One library would merge both `WearableListenerService` entries and both `android_wear_capabilities` arrays into both APKs.                                                                                          | Two modules: `wear:phone` and `wear:watch`.                                                |
| 11  | §3 names and summaries go to the watch                           | Spec §10 says that names, labels and annotations never leave the app for a surface, and with the app lock on the profile name is hidden too.                                                                        | Extend §10. Proposal: with the app lock on, only counts go to the watch. Owner decision.   |
| 12  | Missing                                                          | Spec §6.2: each action has an undo.                                                                                                                                                                                 | `NotificationActions.undo(profile, SilenceId)` exists. Add "Undo" or record the exception. |
| 13  | §4 "Open on phone"                                               | From the watch only `ACTION_VIEW` + `BROWSABLE` + a data URI arrive, and extras are stripped. `Link.kt` uses extras, and the only VIEW filter is the login redirect.                                                | New URI link and intent filter (3.5).                                                      |
| 14  | §8 pairing test of two emulators                                 | The pairing assistant needs the Play Store on the phone image and a companion app. The nix image is `google_apis_ps16k`, without the Play Store.                                                                    | Manual test with real devices. The watch emulator alone is fine.                           |
| 15  | §8 "development shell gets the system image"                     | `scripts/e2e.sh` fails if the SDK has more than one system image.                                                                                                                                                   | A separate SDK composition only for the Wear emulator.                                     |
| 16  | §5 "ranged value"                                                | A count has no maximum.                                                                                                                                                                                             | `SHORT_TEXT` only, or define the range (for example critical of all firing).               |
| 17  | §9 second APK                                                    | Paths and file lists are fixed in 5 scripts and their tests.                                                                                                                                                        | List in 3.8.                                                                               |
| 18  | §5 tile only                                                     | On Wear OS 7, tiles evolve into Wear Widgets.                                                                                                                                                                       | Tile in v1, widget later (1.3).                                                            |

## 1. Question A: reference sources

Versions are from the Maven metadata of Google and Maven Central **[ran]**, licences from the POMs **[ran]**.

### 1.1 Libraries

| Purpose       | Artifact                                                                                      | Version                                                  | Licence                                                       |
| ------------- | --------------------------------------------------------------------------------------------- | -------------------------------------------------------- | ------------------------------------------------------------- |
| UI            | `androidx.wear.compose:compose-material3`, `compose-foundation`                               | **1.7.2** stable (2026-11-18), 1.8.0-beta01 (2026-12-16) | Apache-2.0                                                    |
| Navigation    | `androidx.wear.compose:compose-navigation3`                                                   | 1.7.2                                                    | Apache-2.0                                                    |
| Tile          | `androidx.wear.tiles:tiles`                                                                   | 1.6.2                                                    | Apache-2.0                                                    |
| Tile layout   | `androidx.wear.protolayout:protolayout`, `protolayout-material3`, `protolayout-expression`    | 1.4.2                                                    | Apache-2.0                                                    |
| Tile preview  | `tiles-tooling-preview`, `tiles-tooling` (debug), `tiles-renderer` (test)                     | 1.6.2                                                    | Apache-2.0                                                    |
| Tile tests    | `tiles-testing` (`TestTileClient`), `protolayout-testing` (`LayoutElementAssertionsProvider`) | 1.6.2, 1.4.2                                             | Apache-2.0                                                    |
| Complication  | `androidx.wear.watchface:watchface-complications-data-source-ktx`                             | 1.3.0                                                    | Apache-2.0                                                    |
| Data Layer    | `com.google.android.gms:play-services-wearable`                                               | 20.0.1                                                   | **Android SDK License, proprietary**                          |
| Open on phone | `androidx.wear:wear-remote-interactions`                                                      | 1.2.0 stable, 1.3.0-rc01                                 | Apache-2.0, but it brings `play-services-wearable` at runtime |
| Previews      | `androidx.wear:wear-tooling-preview`                                                          | 1.0.0                                                    | Apache-2.0                                                    |
| Wear Widgets  | `androidx.glance.wear:wear`                                                                   | 1.0.0-alpha25, no stable version                         | [assumed] Apache-2.0                                          |

- Take Wear Compose **1.7.2**. Its AAR needs `compileSdk` 37.0 and AGP 9.1, minSdk 25 **[ran]**. The project has 37.2, AGP 9.5.3 and
  minSdk 36. 1.8.0-beta01 is feature complete and needs `compileSdk` 37.2, which also fits. It adds `PullToRefreshBox`, `DurationPicker` and predictive back in
  `Dialog`, none of which this feature needs.
- 1.7.2 contains `AppScaffold`, `ScreenScaffold`, `EdgeButton`, `ConfirmationDialog`, `SwipeToReveal`, `TransformationSpec`,
  `SurfaceTransformation`, `DynamicColorScheme` and the marker `ExperimentalWearComposeMaterial3Api` **[ran: class list]**.
  `TransformingLazyColumn` is in `compose-foundation` [not checked in the AAR].
- Tiles and complications have no Google Play services in their direct POM dependencies **[ran]**. Only the Data Layer and
  remote interactions do.
- Do not mix the phone `androidx.compose.material3` with the Wear one in one APK. They have separate themes.

### 1.2 Documentation and samples

- Compose, tiles, complications, Data Layer: `developer.android.com/training/wearables/...`: `data/overview`, `data/data-items`,
  `data/events`, `tiles/get_started`, `complications/exposing-data`, `apps/standalone-apps`, `notifications/bridger`,
  `versions/6/changes`, `versions/7/changes`, `widgets/migration`. All read today.
- `github.com/android/wear-os-samples`, Apache-2.0: `ComposeStarter` (screens, Roborazzi), `DataLayer` (play-services-wearable
  20.0.1, Wear Compose 1.6.1), `WearTilesKotlin` (tiles 1.6.0, protolayout-material3 1.4.0), `Complications`, `WearWidget`.
  Pin a commit when code is ported, and list it in `NOTICE.md`.
- **Horologist** (`github.com/google/horologist`, `com.google.android.horologist:*`). Branch 0.7.x is maintenance (0.7.15 is what
  the DataLayer sample uses), 0.8.x is active and alpha (0.8.4-alpha, 2026-08-10). Useful to _read_: `datalayer-watch`/`datalayer-phone`
  (availability check, install status, launch on the other device) and `roboscreenshots` (`WearDevice`, `WearScreenshotTest`).
  **Do not depend on it**: the datalayer artifact brings tiles, complications and remote interactions, its guide says that it is
  not for complex interactions, and `WearScreenshotTest` still uses the Material 2 theme and `sdk = 35`.

### 1.3 Platform

- Wear OS 6 = API 36, Wear OS 7 = API 37 **[read]**. The 37.2 image is named "Wear OS 7.1" **[ran]**. minSdk 36 thus means Wear OS 6 or later,
  equal to the draft. `targetSdk` 37 works for both.
- Wear OS 6: the top activity stays resumed and visible in ambient mode, so alert names can stay visible on the wrist. Tile enter/leave
  events are batched. All tiles use the system font.
- Wear OS 7: Wear Widgets (Glance + Remote Compose) follow tiles. Google recommends _both_ services for an app with a tile:
  Wear OS 6 and Wear OS 7 without partial height (Pixel Watch) use the tile, Wear OS 7 with partial height (Galaxy Watch) uses the
  widget. The library is alpha. Spec §4.4 permits alpha libraries only for Compose Material 3. Proposal: tile now, widget as a later item, linked with the
  `group` attribute. How a tile without a widget looks on a Galaxy Watch with Wear OS 7 is not stated in the pages I read.

### 1.4 Data Layer rules [read]

- The package name and the signature must match on both devices. No store requirement is named. I found no primary source
  that a pair of **sideloaded** apps syncs, nor one that denies it. Only a real watch can prove it, as §10 of the draft says.
- Data item: at most 100 KB. Message: "generally not larger than 100k". A watch on Bluetooth LE can have only 4 KB/s, so aim for
  at most 20 KB: cut the name at 100 and the summary at 200 characters, and send only the chosen labels.
- Without `setUrgent()` a data item can wait up to 30 minutes. Use `setUrgent()`.
- A data item with equal bytes is no change and causes no event [assumed from known behaviour, not in the pages read].
- Data items are stored and arrive when the watch connects again. Messages need a connected node, and "sent" does not mean "delivered".
- `MessageClient.sendRequest` returns the answer of the other side and fails after 1 minute. `WearableListenerService.onRequest`
  returns `Task<byte[]>` **[ran: javap on 20.0.1]**. This is exactly "show the confirmation only after the phone answered".
- The transport is Bluetooth, or **Google servers** if Bluetooth is not available, then end-to-end encrypted. Spec §10 and the user page must say this.
- Check `GoogleApiAvailability.checkApiAvailability` before use, otherwise a call throws.
- It works only with an Android phone, not with an iPhone.
- `res/values/wear.xml` (`android_wear_capabilities`) needs a keep file in `res/raw`, because our release build shrinks resources.

### 1.5 Tests

- Roborazzi 1.84.0 has `RobolectricDeviceQualifiers.WearOSSmallRound` (192 dp), `WearOSLargeRound` (227 dp), `WearOSXLRound` (240 dp) **[ran]**.
  `RecordOptions(applyDeviceCrop = true)` cuts the image round (as in Horologist).
- Tile, content: `LayoutElementAssertionsProvider` finds elements in the layout. Service: `TestTileClient`.
- Tile, image: `TileRenderer` of `tiles-renderer` inflates the tile into a `ViewGroup`, and Roborazzi captures this view. No page or
  sample that I read shows this under Robolectric, so **work package 0 must prove it**. Fallback: a layout assertion plus an image from the emulator.
- `tiles-testing` brings Robolectric 4.16.1 and Guava. Gradle takes our 4.18.1. The combination is assumed.
- Complication: call `onComplicationRequest` and `getPreviewData` directly.
- Data Layer: no official fake. Use a small port and a fake, as `FirebaseSdk` / `FakeFirebase`.

### 1.6 Images of nix [ran]

`nix/android-sdk.nix` uses `pkgs.androidenv.composeAndroidPackages` with one platform (37.2) and one image type (`google_apis_ps16k`).
The locked nixpkgs `repo.json` has these Wear images, all under `android-sdk-license`:

| API                                  | Type                                          | ABI               |
| ------------------------------------ | --------------------------------------------- | ----------------- |
| 33, 34, 35                           | `android-wear`                                | x86_64, arm64-v8a |
| **36**, **36.1**, **37.0**, **37.2** | **`android-wear-signed`** (new name since 36) | x86_64, arm64-v8a |

`nix eval` of a composition with `android-wear-signed`, x86_64 and each of 36, 36.1, 37.0 and 37.2 succeeds. I did not build or start one: an image is
1.1 to 1.35 GB and this machine has no `/dev/kvm`. The type `android-wear` does not exist for API 36, so an expression with this name gives an SDK without an image.

### 1.7 A watch part for `foss`

| Way                                                                                                                      | Works without Google code                                                                                                                              | Cost                                                                                                                                                                                          |
| ------------------------------------------------------------------------------------------------------------------------ | ------------------------------------------------------------------------------------------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Bridged notifications                                                                                                    | Yes, exists today. The Wear companion app of the watch maker is still on the phone.                                                                    | None. Document it, with the limit of row 9.                                                                                                                                                   |
| `org.microg.gms:play-services-wearable` 0.3.14.250932 (Maven Central, Apache-2.0) instead of the Google client in `foss` | The client is free. It still needs Play services (or microG) on the phone and Play services on the watch.                                              | Small in code, high in risk: another API level (based on 17.1.0, `sendRequest` probably absent [assumed]), and the same package names, which `FlavorTest` forbids. Needs a test on devices.   |
| microG as the service on the phone                                                                                       | In its current source, capability calls and cloud sync log "unimplemented", and `WearableImpl` has only a TCP server and no Bluetooth code **[read]**. | Not usable for this feature now.                                                                                                                                                              |
| Standalone watch with own login                                                                                          | Yes. Tiles, complications and Wear Compose need no Play services.                                                                                      | A follow-up of its own: login on the watch, encrypted storage on the watch, `ACCESS_LOCAL_NETWORK`, own refresh, battery. `core:auth`, `data:alertmanager` and `core:device` could be reused. |
| Own Bluetooth channel                                                                                                    | Yes                                                                                                                                                    | Highest: own pairing, encryption, background service. Google says that the Data Layer is the only API for this.                                                                               |

Recommendation: keep "only `full`". `core:wear` must stay free of Google types, so a standalone watch can use the same screens and tile later.

## 2. Question B: what exists and is reused

| Existing                                                                                                      | Where                                            | Use                                                                                                                              |
| ------------------------------------------------------------------------------------------------------------- | ------------------------------------------------ | -------------------------------------------------------------------------------------------------------------------------------- |
| `AlertObserver`, `ObservedAlertSource`                                                                        | `core:alerts`, bound by `@IntoSet`               | Gets each answer (also failures) of the list screen, polling, push and widgets. `groups()` gives the distinct alerts too.        |
| `activeBySeverity()`, `ACTIVE_STATES`, `DescribedAlert.name/summary/severity`, `Fingerprint`, `AlertSeverity` | `core:alerts`                                    | Counts, the 50 alerts, the wire format. All serializable or simple.                                                              |
| `NotificationActions.run / undo`, `ActionResult`, `NotificationAction`                                        | `core:notify`, provided in `app/push/PushModule` | The executor. It reads the alerts again and changes only those that are still `ACTIVE`.                                          |
| `NotificationRules.needsUnlock`, `NotificationStore`                                                          | `core:notify`                                    | Pattern and place for the watch rule.                                                                                            |
| `AppLockSettings`, `DeviceUnlock`, `PromptedUnlock`                                                           | `core:model`, `core:device`                      | The app lock state, and the unlock before the new setting changes.                                                               |
| `SurfaceState`, `SurfaceStore`, `SurfaceFollower`, `SurfaceWork.refreshNow`                                   | `core:surface`, `surface`                        | The 15 minute refresh, with the new field `hasWatch`.                                                                            |
| `ReadProblem`, `toProblem()`, `isFreshAt`, `FRESH_FOR`                                                        | `core:surface`                                   | Reasons without server text, stale rule. The last three are `internal`. Move freshness to `core:model` so both use one constant. |
| `FcmModule`, `FcmService`, `FcmThreads.finish`, `FirebaseSdk`                                                 | `push:fcm`                                       | Pattern for a Google-only module: multibinding, service with `@EntryPoint`, bounded blocking, port around the SDK.               |
| `Link`, `ActivityLinks`, `LinkViewModel`, `LinkedScreens`                                                     | `app/link`                                       | "Open on phone", behind the app lock. `LinkViewModel` already refuses an unknown profile.                                        |
| `FakeAlertSource`, `FakeSilenceControl`, `FakeNotificationStore`, `FakeSurfaceStore`, `FakeAppLockSettings`   | `testing:fakes`                                  | Tests of the phone side.                                                                                                         |

`ActionWork` in `push:notifications` runs the action **and** starts the refresh that keeps the notification state right. It is `internal`
and needs a `NotificationTag`. Move its rule (which results need `RefreshQueue.refresh`, and with which `RefreshScope`) to `core:notify`, otherwise the
watch duplicates it. The watch handler must also call `AlertSource.alerts(profile)` after a write, because `RefreshWorker` skips a profile with notifications off.

## 3. Design

### 3.1 Module graph entries

```
app                ──▶ ... , wear:phone
wear:app           ──▶ wear:tile, wear:watch, core:look, core:wear, core:alerts, core:model
wear:tile          ──▶ core:look, core:wear, core:alerts, core:model
wear:watch         ──▶ core:wear, core:model
wear:phone         ──▶ core:wear, core:surface, core:alerts, core:notify, core:model
core:wear          ──▶ core:alerts, core:notify, core:model
core:look          ──▶ core:alerts
core:ui            ──▶ core:look, core:alerts, core:model
```

An edge that nobody uses fails `ModuleGraphTest`, so add each edge with its first use.

| Module       | Type                | Content                                                                                                                                                                                                                    |
| ------------ | ------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `core:wear`  | JVM, no Google type | `WatchAlerts` (data item), `WatchRequest`/`WatchAnswer`, version, JSON, limits, stale rule. Ports `PhoneLink` (watch side) and `WatchOutlet` (phone side). Phone rules: `WatchPublisher : AlertObserver`, `WatchRequests`. |
| `wear:phone` | Android, Google     | Phone side: `DataClient`, `WearableListenerService.onRequest`, capability of the watch, `wear.xml`. Only through `fullImplementation`.                                                                                     |
| `wear:watch` | Android, Google     | Watch side: listener for the data item, `sendRequest`, remote activity, `wear.xml`.                                                                                                                                        |
| `wear:tile`  | Android             | `TileService`, complication service, no Google library.                                                                                                                                                                    |
| `wear:app`   | Android application | Screens, view models, Hilt, manifest.                                                                                                                                                                                      |
| `core:look`  | Android             | `Severity`, its fixed colours and its icons from `core:ui`, without a Material 3 dependency.                                                                                                                               |

Why `core:look`: `core:ui` has `api(compose.material3)` and Navigation 3, so the watch APK would get the phone Material library on its class path. A copy of
colours or icons is refused by jscpd and `DrawableTest`. 43 files import `core.ui.R`, 14 of them in `core:ui` **[ran]**, and only those with a severity icon
change. Cheaper alternative: `wear:app ──▶ core:ui` and trust R8. This keeps two Material themes on the class path, so I advise against it.

### 3.2 Data

`WatchPublisher.onAlerts` runs inside `ObservedAlertSource.tell`, and **the caller waits for each observer**. A slow Play services call would delay the
alert list. Rules:

- Return at once if no watch has the capability. Put a limit (for example 2 seconds) on `putDataItem`, and never let an exception out.
- The open alert list reads every 30 seconds (`AlertFeed.INTERVAL`). Write only if the content changed or the written time is older than 10 minutes.
- One item per profile, `/alerts/<profile id>`, always urgent. Delete it when the profile is deleted or signed out. Write it again when the app lock changes.
- A failure keeps the alerts and adds a `ReadProblem`, as `Reading` does.
- The version is the first field, and unknown fields are ignored. Both directions need the case "update the other app": the draft has only "Update the watch app".
- `core:wear` sorts with the order of `groupedBy` (severity, then newest) and sends the total, so the watch can say "50 of 73".

### 3.3 Watch surfaces

- Tile: `requestUpdate` when a data item arrives. The stale mark must appear without a new item, so give two timeline entries: valid until `readAt + 30 min`, then stale. Tap: the launch intent of the own package.
- Complication: `UPDATE_PERIOD_SECONDS` = 0 and push updates. Google asks for at most one `requestUpdate` per 5 minutes on average, so request only when the counts change. The timeline service gives the stale state.
- Manifest: permission `BIND_TILE_PROVIDER` and `BIND_COMPLICATION_PROVIDER` on the exported services, `uses-feature android.hardware.type.watch`, `com.google.android.wearable.standalone` = `false`. A tile needs a preview image (400 × 400 px). `allowBackup=false` as in `app`.
- `data_extraction_rules.xml` of `app` would be a clone. Use one shared file or extend the ignore entry in `.jscpd.json`.

### 3.4 Actions

`sendRequest("/act", WatchRequest(version, profile, action, fingerprint))` → `WatchRequests` checks the profile, the rule and the fingerprint format →
`NotificationActions.run` with a limit of 8 seconds, as `ActionRunner` → `WatchAnswer`: Done(silence), NothingToDo, ConfirmOnPhone, UnlockOnPhone, Failed(reason), Unknown.
Answer "unknown" after a timeout, because the silence can exist. Never repeat a write.

Rule to decide. Proposal: the watch refuses without a lock or while locked. The phone refuses with the app lock on, unless the new setting is on. A locked phone alone
does not refuse, because the watch is unlocked on the wrist. This is weaker than the notification rule, so it needs a line in spec §10.
Place of the setting: `NotificationRules.areWatchActionsEnabled = false`. `notifications.json` falls back to its defaults if it is damaged, which is the safe value. The screen
`feature:notifications` must hide it in `foss`: give the feature a port that says whether a watch can exist, unbound or false in `foss`.

### 3.5 Open on phone

`RemoteActivityHelper.startRemoteActivity` strips everything but the action, the categories and the data. Add a VIEW filter to `MainActivity` with an
own URI, for example `<scheme>://alert/<profile>/<fingerprint>`, distinct from the login redirect that `intent.loginRedirect()` reads. Any web page
can open such a URI, so it may only open a screen: known profile, fingerprint as 16 hex digits, no write. Needs a new `Link.Alert`, which leads to `AlertKey(fingerprint)`.
A test must prove that the redirect and the link do not take each other's intent. In 1.3.0-rc01 `startRemoteActivityAttemptUnlock` can also unlock the phone on API 37.

### 3.6 Build logic: a new plugin is needed

`dragoneye.android.application` applies the baseline profile plugin (with `mergeIntoMain`, extra build types and no producer for the watch) and the `foss` check.
`dragoneye.android.compose` adds the phone `compose-material3` and its opt-in markers. So:

1. Split the common part into a base used by both (SDK levels, R8, `dependenciesInfo`, `versionCode`, Hilt, quality).
2. Add `dragoneye.wear.application` and a Wear variant of the Compose plugin with the marker `ExperimentalWearComposeMaterial3Api`.
3. `versionName` has one source: exactly one line in `app/build.gradle.kts`, which `release-lib.sh` and `release.sh` read and write. The Wear plugin should read this line (`providers.fileContents`) and not have its own.

`wear:app` has no flavor. Same `applicationId`, but the namespace is `...wear.app`, because `ModuleBorderTest` wants the package to follow the module.

### 3.7 Architecture tests

- `FlavorTest`: `GOOGLE_MODULE` becomes a map: `:push:fcm` and `:wear:phone` only by `fullImplementation` in `:app`, `:wear:watch` only by `:wear:app`. The regex `libs\.(firebase|play)` does not see `libs.androidx.wear.remote.interactions`, which brings Play services. Add it.
- `GoogleFreeTask` needs no change. It reads the resolved libraries of `foss`, so it finds a wrong edge to `wear:phone`.
- `ScreenTest` reads only `:feature:` and `:app`. Add `:wear:app`, otherwise its screens need neither preview nor image.
- `ModuleGraphTest` and `ModuleBorderTest` need no code change [assumed from reading]. The graph and the table of §4.3 do.
- `testing:screens`: add `WATCH_SMALL`, `WATCH_LARGE` and a `picture` that takes the theme as a parameter. `Themed` always uses `DragonEyeTheme`.
- `testing:fakes`: `FakePhoneLink`, `FakeWatchOutlet`, contract tests, and the edge to `core:wear`.

### 3.8 Release and nix

- `release-lib.sh` (`unsigned_apk` knows only `app/.../<flavor>/`), `apk-checksums.sh`, `sign-release.sh` (loop `full foss`), `publish-release.sh` (exact file list), `check-reproducible.sh` (Gradle tasks).
- Tests: `test-lib.sh` (`unsigned_release`, `installable_release`), `apk-checksums.test.sh` (expects 3 lines), `sign-release.test.sh`, `publish-release.test.sh`, `e2e-signing.test.sh`.
- `ci.yml`: the build command, the APK path `wear/app/build/outputs/apk/release/app-release-unsigned.apk` [assumed name], the R8 mapping path. The steps of the release job stay the same, so the fixed step list in `check-pipeline.sh` should stay valid.
- Name: `sign-release.sh` writes `dragoneye-<version>-<flavor>.apk`. Use `dragoneye-<version>-wear.apk`, not `dragoneye-wear-<version>.apk`.
- Texts: spec §7.6 ("two APKs", "these four files"), `docs/src/releases.md`.
- nix: parameters for platform and image type in `android-sdk.nix`, a second `emulator` output with its own SDK. `scripts/emulator.sh` has the fixed device `pixel_7` and a name from the API version, so a Wear device of 37.2 would collide. The draft command `nix run .#emulator -- wear` passes `wear` to the emulator today. Use `nix run .#emulator-wear`. Test 36 (minimum) and 37.2.
- User page `docs/src/watch.md` with at least one image. `docs/images.css` may need a rule for round images.

## 4. Work packages

| WP  | Content                                                                                                                                                                                       | Files owned                                                                                             | After |
| --- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | ----- |
| 0   | Proof: smallest `wear:app` with the new plugins, one screen image and one tile image under Robolectric, R8 build. Stop and report if the tile image fails.                                    | `build-logic/`, `gradle/libs.versions.toml`, `settings.gradle.kts`, skeleton of `wear/app`, `wear/tile` | –     |
| 1   | `core:wear`: format, limits, stale rule, ports, `WatchPublisher`, `WatchRequests`. Move freshness to `core:model` and the refresh rule of `ActionWork` to `core:notify`. Fakes and contracts. | `core/wear`, `core/model`, `core/notify`, `core/surface`, `push/notifications`, `testing/fakes`         | 0     |
| 2   | `core:look` out of `core:ui`, watch sizes in `testing:screens`                                                                                                                                | `core/look`, `core/ui`, `testing/screens`, `NOTICE.md`                                                  | 0     |
| 3   | `wear:phone`, setting in `feature:notifications`, link and manifest in `app`                                                                                                                  | `wear/phone`, `feature/notifications`, `app/`                                                           | 1     |
| 4   | `wear:watch`                                                                                                                                                                                  | `wear/watch`                                                                                            | 1     |
| 5   | Screens and view models                                                                                                                                                                       | `wear/app`                                                                                              | 1, 2  |
| 6   | Tile and complication                                                                                                                                                                         | `wear/tile`                                                                                             | 1, 2  |
| 7   | Release scripts, `ci.yml`, nix emulator                                                                                                                                                       | `scripts/`, `.github/`, `nix/`, `flake.nix`                                                             | 0     |
| 8   | Spec §4.3, §4.4, §5.3, §7.6, §8.4, §10, §13, architecture tests, user page, test with a real watch                                                                                            | `docs/`, `architecture-tests/`, `AGENTS.md`                                                             | 3–7   |

- Parallel: 1, 2 and 7. Then 3, 4, 5 and 6.
- Shared files have one owner. WP 0 adds **all** catalog entries, module entries and empty modules at once. The graph in `docs/spec.md` and `FlavorTest` must change together with the edges, so the coordinator edits them at each merge, not the packages.
- WP 2 touches `core/ui`, and the current staged work touches `app/`, `core/surface`, `architecture-tests/` and `AGENTS.md`. Start only after that work is committed.

## 5. Questions for the owner

1. App lock on: may alert names go to the watch, or only the counts? Proposal: only the counts.
2. Actions from the watch while the phone is locked and the app lock is off: allowed? Proposal: yes, if the watch has a lock.
3. "Acknowledged" separate from "Silenced" on the watch? It costs one more request per refresh. Proposal: no.
4. Undo on the watch? Proposal: yes, on the confirmation screen.
5. A Wear Widget (alpha library) in this follow-up? Proposal: later.
6. Is a real watch available? Without one, the sync of two sideloaded apps stays unproven, and the feature should not be called done.
7. Data can pass Google servers, end-to-end encrypted. Accepted?

## 6. Not verified

- The sync of two sideloaded apps, the behaviour of bridged actions, and whether other callers can reach the exported listener service. The fields are thus always validated.
- The tile image under Robolectric, Wear Compose 1.7.2 with Compose BOM 2026.12.00 and Robolectric 4.18.1, and new findings of Lint (`checkAllWarnings`), detekt or the dependency analysis for the Wear libraries.
- The device ID of a round watch for `avdmanager` (probably `wearos_large_round`), and the start of the Wear images.
- microG: only its `master` source files `WearableServiceImpl` and `WearableImpl` were read, not its releases or open pull requests.
- The web pages for tile testing and Compose screenshot testing gave 404. Context7 had no Wear part for Roborazzi, so the class files were read.
- Skills: none was invoked, because no code and no project documentation was written.
