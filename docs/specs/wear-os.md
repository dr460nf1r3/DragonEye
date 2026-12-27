# Wear OS tile and app

Follow-up 2. A watch shows the alerts of the phone app and can acknowledge and silence them.

## 1. Decisions

| Topic      | Decision                                                                                                   |
| ---------- | ---------------------------------------------------------------------------------------------------------- |
| Data       | The phone sends the alerts to the watch through the Wearable Data Layer.                                   |
| Credential | The watch has none. It makes no request to Grafana or to the relay.                                        |
| Flavor     | Only `full`, because the Data Layer is a library of Google Play services. `foss` has no watch part.        |
| Actions    | Acknowledge, and silence with a fixed duration. The phone executes them.                                   |
| Platform   | Wear OS 6 (API 36) or later, Compose for Wear OS with Material 3 Expressive.                               |
| Content    | With the app lock on, the watch gets only the counts. With the app lock off, it also gets the alert names. |
| Widget     | The tile now. The Wear Widget of Wear OS 7 comes later, because its library is alpha.                      |

## 2. Reference sources

- Wear Compose Material 3 1.7.2 (Apache-2.0): The watch screens.
- Wear Tiles, ProtoLayout Material 3 1.6.2, 1.4.2 (Apache-2.0): The tile.
- Complications data source 1.3.0 (Apache-2.0): The complication.
- `play-services-wearable` 20.0.1 (proprietary): The link, in `full` only.
- `android/wear-os-samples` (Apache-2.0): To read. It is not a dependency.
- Horologist 0.7.15 (Apache-2.0): To read. It is not a dependency.

## 3. Modules

| Module       | Type    | Content                                                                           |
| ------------ | ------- | --------------------------------------------------------------------------------- |
| `core:wear`  | JVM     | The messages between phone and watch, their versions and their encoding.          |
| `core:look`  | Android | Colours, type and spacing roles without a Material library, split from `core:ui`. |
| `wear:phone` | Android | The phone side of the Data Layer. `app` has it as `fullImplementation` only.      |
| `wear:watch` | Android | The watch side of the Data Layer.                                                 |
| `wear:app`   | Android | The watch application: alert list, alert detail, confirmation.                    |
| `wear:tile`  | Android | The tile and the complication.                                                    |

- `wear:phone` and `wear:watch` are the only modules of the feature with a Google library. One shared module
  would put both services into both APKs.
- `FlavorTest` checks that `foss` has no class of them, as it does for `push:fcm`.
- `build-logic` gets the plugin `dragoneye.wear.application`, and the Compose plugin gets a Wear variant.
- The watch application has the application ID of the phone app and is signed with the same key, which the Data Layer needs.
- The first work package is a proof build: a Wear application that builds with the SDK of nix, and a tile image
  from a JVM test. When the tile image is not possible, the tile has layout tests only, and this file says so.

## 4. Data from the phone

- The phone writes one data item per profile: the counts by severity and the time of the data. With the app lock off,
  it also has at most 50 firing alerts with name, severity, summary, start, fingerprint and the state silenced.
  An item is smaller than 100 KB, which is the limit of the Data Layer.
- An acknowledged alert shows as silenced. A separate state would cost one request more per refresh.
- The source is a new `AlertObserver` that the alert refresh calls. It has a time limit, because the refresh waits for
  each observer. `RefreshScope` is not the source, because it carries no alert data.
- `SurfaceState` gets the field `hasWatch`, so that a watch alone keeps the refresh of the surfaces active.
- The phone marks the item as urgent. Without the mark, the Data Layer can hold an item for 30 minutes.
- The watch can ask for a refresh with a request. The phone answers with a new data item or with a reason:
  no network, login needed, app locked.
- The watch shows the age of the data. Data older than 30 minutes has a stale mark, as on the widgets.
- A change of the message format has a version number. A watch with an older version shows "Update the watch app".
- The Data Layer can send the data through servers of Google, encrypted from end to end. The documentation page says this.

## 5. Watch application

- The start screen is the alert list of the active profile, with the highest severity first. A profile
  chip changes the profile when more than one exists.
- The detail of an alert shows name, severity, start, summary and the most important labels.
- The detail has the actions "Acknowledge", "Silence 1 h" and "Open on phone". With the app lock on, the list has
  no names, and the watch shows the counts and "Open on phone" only.
- After an action, the watch shows "Undo" for 10 seconds, as the phone does. The phone sends the request after this time.
- A silence that covers more than 10 alerts is refused with "Confirm on the phone", because the watch cannot show them.
- "Open on phone" uses a URI link of the phone app, because Wear OS removes the extras of an intent.
- A failure shows the reason.
- The list uses `TransformingLazyColumn`, rotary input and the edge button of Material 3 Expressive.
- The empty state says that no alert fires, with the time of the data.

## 6. Tile and complication

- The tile shows the count of firing alerts by severity and the name of the most severe alert. A tap opens the watch application.
- The complication shows the count of the critical and warning alerts (short text and ranged value types).
- Both read the data item. They make no request.

## 7. Actions and the locks

- The phone executes an action with the code of the notification actions (`NotificationActions`), which gets the
  check of `ConfirmationGuard` for this follow-up.
- App lock on: the watch has no alert list and thus no action.
- App lock off, phone locked: the action is accepted when the watch has a screen lock and is unlocked. The watch states
  this in each request. The setting "Actions from the watch" turns this off.
- The phone accepts a message only from a node of the Data Layer, which Play services restricts to the same
  application ID and signature. It still validates each field and treats the fingerprint as untrusted input.
- The bridged notifications of the phone keep the rule of section 10: their actions that write are off on a locked phone by default.

## 8. Not in this follow-up

- A standalone watch that logs in to Grafana by itself.
- A watch part for `foss`.
- Dashboards, charts and logs on the watch.
- Notifications of the watch application. The bridged notifications of the phone already appear on the watch, with their actions.

## 9. Tests

- Unit tests: encoding and versions of `core:wear`, the 50 alert limit, the stale rule, each refusal reason, the app lock rule.
- Robolectric tests of both sides against a fake Data Layer in `testing:fakes`, with a contract test.
- Screen images of the watch screens on a round device, small and large, and of the tile.
- The nix development shell gets a Wear OS system image (`android-wear-signed`) in its own SDK composition, for
  `nix run .#emulator -- wear`. A pairing test of two emulators is not possible, because the phone image has no Play Store.
- The sync, the actions and the tile need a test on a real watch before the follow-up is done.
- User documentation: a page "Watch" with images.

## 10. Release

- The release has a second APK `dragoneye-wear-<version>.apk` with a checksum. The user installs it with adb or a
  sideload tool, because GitHub releases cannot install to a watch. The documentation page gives the steps.
- The pipeline builds and signs it in the release job with the same key. The release scripts and their tests handle two APKs.

## 11. Open

- Whether the Data Layer syncs between two sideloaded apps. No source says so. The owner has a watch with Wear OS 6,
  and the proof build is tested on it before the other work packages start.

The owner accepts the transport through servers of Google for `full`.
