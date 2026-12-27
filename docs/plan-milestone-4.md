# Milestone 4: parallel packages

Each package runs in its own cloud session, on its own branch, from the newest `feat/base-spec` with the contracts. Give a session
the part "For every package" and its own package. It needs nothing else that is not in the repository.

| Package                              | Branch                       | Starts       |
| ------------------------------------ | ---------------------------- | ------------ |
| A. Android notifications and actions | `feat/push-notifications`    | at once      |
| B. Background work                   | `feat/push-work`             | at once      |
| C. UnifiedPush on the phone          | `feat/push-unifiedpush`      | at once      |
| D. FCM on the phone                  | `feat/push-fcm`              | at once      |
| E. Notification settings             | `feat/notification-settings` | at once      |
| F. FCM sender of the relay           | `feat/relay-fcm`             | at once      |
| G. Integration                       | `feat/push-integration`      | after A to F |

A to F share no file, so their branches merge in any order without a conflict.

# For every package

## Read first

`AGENTS.md`, and `docs/spec.md` 4.3, 4.6, 6.4, 8, 9 and 10. The KDoc of the contracts in `core/notify` is a part of the
specification of each package. `core/device` is the model for an Android library with Hilt and Robolectric, and
`feature/history` for a small feature.

## Skills

Invoke `kotlinsense:kotlin-android-patterns` before Kotlin code, `mobile-design-skills:mobile-design-android` before a
screen or a notification, `kotlinsense:kotlin-diagnostics` at the first compiler error and
`technical-voice:technical-voice` before a docs page. The specification wins over a skill: no `!!`, `Outcome` and
`StackError` instead of `Result`.

## Rules

- Test first. The test fails for the correct reason before the code exists.
- Change only the files that the package owns. `settings.gradle.kts` has the modules and `gradle/libs.versions.toml` has
  the libraries. The contracts and the fakes are stable. If one is wrong or missing, write the exact request into the
  report.
- A decision belongs to `core:notify`. An Android module translates between Android and the contract, so an `if` about
  alerts, quiet hours or the lock screen in it is a mistake.
- A screen uses the spacing tokens of `core:ui` and no `dp` value of its own for a space. The lint rule `HardcodedSpacing`
  checks it. If the tokens are not in `core:ui`, the branch does not start from the newest `feat/base-spec`.
- Never log or show an endpoint, a fingerprint, a token or the text of a push message. A label of an alert is only in the
  notification itself.
- Only G creates objects in the Hilt graph that need more than one push module. A class of A to D has `@Inject`, and a
  Hilt module in its own Gradle module binds it to the contract.
- The docs page describes only what exists. Do not add it to `SUMMARY.md`, G does.
- Commit with conventional commits on the branch of the package.

## Builds

```sh
nix develop -c gradle :push:x:testDebugUnitTest --tests '*Name*'                  # while you work
nix develop -c gradle :push:x:check :push:x:projectHealth :architecture-tests:check   # the proof
nix develop -c jscpd .                                                            # no clone
nix develop -c scripts/check-file-size.sh
```

New files need `git add` before nix sees them. The report has the commands of the proof with the number of tests, the
mutations of tests that were written after the code, the images that were looked at, the skills, the requests and what is
not verified.

## Contracts

All of them are in `core:notify`, in the package `org.dr460nf1r3.dragoneye.core.notify`.

| Contract                                      | Implemented by        | Use                                                                    |
| --------------------------------------------- | --------------------- | ---------------------------------------------------------------------- |
| `NotificationStore`                           | `core:device`, exists | Rules of the phone, state and choices of each profile                  |
| `DeviceRegistry`                              | `data:relay`, exists  | `GET /api/v1/push`, `PUT` and `DELETE /api/v1/devices/{id}`            |
| `NotificationDisplay`                         | A                     | Shows a `NotificationPlan`                                             |
| `RefreshQueue`                                | B                     | Puts a refresh into the queue of WorkManager                           |
| `PushTransport`                               | C and D, one for each | Registers a profile at a push service                                  |
| `PushDistributors`                            | C                     | The distributors on the phone and the choice of the user               |
| `PushEvents`                                  | `PushInbox`, exists   | C and D give it endpoints, problems and messages                       |
| `AlertNotifier.refresh(profile, scope)`       | exists                | B calls it. Reads the alerts and makes the notifications equal to them |
| `NotificationActions.run` and `undo`          | exists                | A calls it when the user touches an action                             |
| `PushRegistrar.sync` and `leave`              | exists                | B calls `sync` each day. G calls both for the changes of the user      |
| `Profile.pollingPeriod(state)`                | exists                | B asks it whether and how often a profile polls                        |
| `NotificationRules.deliveryOf`, `needsUnlock` | exists                | Quiet hours and severity, the rule for the lock screen                 |
| `PushSender`, `PushResult` (in `relay`)       | F                     | Sends one message one time. `AlertFanOut` repeats it                   |

The fakes in `testing:fakes` are `FakeNotificationStore`, `FakeDeviceRegistry`, `FakeNotificationDisplay`,
`FakeRefreshQueue`, `FakePushTransport`, `FakePushDistributors`, `FakePushEvents`, `FakeAlertSource`,
`FakeSilenceControl`, `FakeProfileStore` and `FakeLogger`. The relay has `FakePushSender` in its tests.

# A. Android notifications and actions

- Owns `push/notifications/**` and `docs/src/notifications.md`.

```kotlin
// push/notifications: what the app gives to the module
interface NotificationLinks {
    /** Opens the alerts of the group, or the profile after an error. */
    fun open(profile: ProfileId, labels: Map<String, String>): PendingIntent
}
```

- `NotificationDisplay` with `NotificationManagerCompat`. The key of a notification is its tag. The tag has the ID of the
  profile, so two profiles with the same group have two notifications.
- One channel for each `AlertSeverity` and one for the errors, in a channel group for each profile. A severity has high
  importance for critical and default importance for the others. `Delivery.SILENT` uses `setSilent(true)`, never another
  channel.
- `isUpdateOnly`: look for the tag in `getActiveNotifications`, and do nothing if it is not there.
- Content: severity and name of the first alert, the summary annotation, a line for each more alert. The look of a
  severity comes from `core:ui`. No colour alone says the severity.
- Lock screen: `VISIBILITY_PRIVATE` with a public version that only has the number of alerts by severity.
- Actions through a `BroadcastReceiver` that is not exported: acknowledge, silence for one hour, open. The pending intents
  are immutable. `setAuthenticationRequired(needsUnlock(...))` for the first two. The receiver asks `needsUnlock` again
  with `KeyguardManager.isDeviceLocked`, because the setting can change while the notification is there. The app lock state
  comes from a function that G gives.
- The receiver calls `NotificationActions.run` in work that ends within the 10 seconds of a receiver, or in expedited work.
  `Done` shows "Acknowledged" or "Silenced" with undo and removes itself after 10 seconds. `NothingToDo` removes the
  notification. `OpenApp` opens the alerts, which must not start an activity from the background. The notification
  then changes its text and its only action opens the app. `Failed` shows the reason and offers the action again.
- Tests with Robolectric: `shadowOf(NotificationManager)` for each rule above, the receiver with a locked phone. No image,
  because the system draws the notification.

# B. Background work

- Owns `push/work/**` and `docs/src/background-updates.md`.

```kotlin
// push/work: what the app gives to the module, read with EntryPointAccessors
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationWork {
    fun profiles(): ProfileStore
    fun store(): NotificationStore
    fun notifier(): AlertNotifier
    fun registrar(): PushRegistrar
}

/** Call it one time at the start of the process. */
class WorkSchedule @Inject constructor(/* ... */) { fun start(scope: CoroutineScope) }
```

- `RefreshQueue` with unique expedited work for each profile, `RUN_AS_NON_EXPEDITED_WORK_REQUEST`, a connected network and
  exponential backoff. The scope goes into the input data with `RefreshScope.toJson()`. Use
  `ExistingWorkPolicy.APPEND_OR_REPLACE`, so that a second refresh does not replace the first one. The work gives up after
  5 attempts, because the next refresh also shows the alerts of a failed one.
- `minSdk` is 36, so expedited work needs no foreground service.
- Polling with unique periodic work for each profile with the period from `pollingPeriod`. `WorkSchedule` follows
  `ProfileStore` and `NotificationStore.state`, replaces the work with `UPDATE` when the period changes, and cancels it for
  a profile that is gone. A polling refresh has the scope `Everything`.
- One daily work calls `PushRegistrar.sync`.
- `hilt-work` is not necessary, because an entry point does the same without a second code generator.
- Tests with Robolectric and `WorkManagerTestInitHelper` of `libs.androidx.work.testing`: the unique names, the period, a
  second message, a profile that is gone, the workers with an entry point that has fakes.

# C. UnifiedPush on the phone

- Owns `push/unifiedpush/**` and `docs/src/unifiedpush.md`.
- The connector needs this block, or the build of the app fails with `Duplicate class com.google.crypto.tink`:

```kotlin
implementation(libs.unifiedpush) {
    exclude(group = "com.google.crypto.tink", module = "tink")
}
runtimeOnly(libs.tink.android)
```

- `PushTransport` for `PushWay.UNIFIED_PUSH`. The instance of the connector is the ID of the profile, and `vapid` is
  `PushOffer.vapidKey`. `isAvailable` is true if `PushDistributors.current()` is not null.
- `PushDistributors`: `UnifiedPush.getDistributors`, `getSavedDistributor` and `saveDistributor`. The name comes from the
  package manager. If there is only one distributor, save it without a question.
- A subclass of `PushService` gives each event to `PushEvents`: `onNewEndpoint` with `url`, `pubKey` and `auth`, `onMessage`
  only if the message is `decrypted`, `onRegistrationFailed` and `onUnregistered` as a `PushProblem`. A missing key set in
  `PushEndpoint` is `SERVICE_FAILED`, because the relay only sends encrypted messages.

| `FailedReason`    | `PushProblem`     |
| ----------------- | ----------------- |
| `INTERNAL_ERROR`  | `SERVICE_FAILED`  |
| `NETWORK`         | `SERVICE_FAILED`  |
| `ACTION_REQUIRED` | `ACTION_REQUIRED` |
| `VAPID_REQUIRED`  | `SERVICE_FAILED`  |

- The service ends when its callback returns, so the work must be in a scope that Android does not stop before the call
  to `PushEvents` ends.
- Tests with Robolectric: each event, a message that is not decrypted, zero, one and two distributors. The keys of the
  connector are in its own storage, so put it behind a small interface and test the module without the library.
- The docs page says how to install a distributor and how to use an own ntfy server. The push server must be reachable from
  the relay over HTTPS.

# D. FCM on the phone

- Owns `push/fcm/**` and `docs/src/fcm.md`.
- `PushTransport` for `PushWay.FCM`. `isAvailable` needs `PushOffer.fcm` and Google Play services on the phone.
- No plugin `google-services` and no `google-services.json`. Remove `FirebaseInitProvider` from the merged manifest, and
  create the app with `FirebaseApp.initializeApp(context, FirebaseOptions)` from `FcmApp`. Turn the automatic start of
  Messaging and the export to BigQuery off in the manifest.
- Registration uses the Firebase installation ID of version 26: the meta-data
  `firebase_messaging_installation_id_enabled` is true, `register()` replaces `getToken()`, and
  `onRegistered(installationId)` replaces `onNewToken`. The endpoint is `PushEndpoint.Fcm(installationId)`, and the
  profile in `PushEvents` is null.
- Android starts the process for a message before any screen. The service then needs a Firebase app, so keep the public
  values of the last `FcmApp` in the preferences of the module.
- If a second relay has another project, `isAvailable` is false for it, and the automatic choice takes UnifiedPush.
- `onMessageReceived` gives `data[PushMessage.DATA_KEY]` to `PushEvents.onMessage`. `onDeletedMessages` gives
  `onMessagesLost(PushWay.FCM)`.
- Unregister deletes the registration only if no other profile uses FCM.
- Tests with Robolectric and an interface around the SDK. The report says that nothing ran against Google.
- The docs page says how to create a Firebase project and which two files the relay needs. It says that Google sees the
  fingerprints and the time of each alert.

# E. Notification settings

- Owns `feature/notifications/**`, except the key, and `docs/src/notification-settings.md`.

```kotlin
// feature/notifications/navigation/NotificationEntries.kt
fun EntryProviderScope<NavKey>.notificationEntries(navigator: Navigator, onEditProfile: () -> Unit)
```

- Fakes: `FakeNotificationStore`, `FakePushDistributors`, `FakeProfileStore`, `FakeAlertSource` for the receivers.
- For the active profile: choice of the push service, distributor if there are two or more, receivers, polling period of
  15, 30 or 60 minutes without a relay, and the state: the way, the time of the last registration, the `PushProblem` in
  words with what the user can do.
- For all profiles: a rule for each severity with its usual and its quiet delivery, quiet hours with start, end and days,
  actions on the lock screen. The last one is disabled with a reason while the app lock is on.
- The permission `POST_NOTIFICATIONS`: ask on a press, never when the screen opens. After the second refusal, open the
  system settings of the app.
- Each change of the choice, the distributor or the receivers calls a function `onChanged` from G, which runs
  `PushRegistrar.sync`.
- Tests: view model, screen, each `PushProblem`. Images: push works, a problem, polling, no permission, quiet hours over
  midnight, each light and dark, font scale 2, w900dp.

# F. FCM sender of the relay

- Owns `relay/**` and `docs/src/relay.md`.
- `FcmSender : PushSender` for `PushWay.FCM`, wired in `Main.kt` only if both variables are set. One variable without the
  other is a start error that names the missing one.
  - `DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE`: the key of the service account, with the same rules as the other secret
    files. It is never in a log or in an exception.
  - `DRAGONEYE_RELAY_FCM_APP_FILE`: the `google-services.json` of the operator, which gives the `FcmApp` of the
    `PushOffer`. It is not a secret. The file must name the application ID of DragonEye and the project of the key.
- The access token comes from the service account with a signed JWT (RFC 7523, RS256, scope
  `https://www.googleapis.com/auth/firebase.messaging`) from the `token_uri` of the file. Accept only an HTTPS `token_uri`.
  Keep the token in memory and get a new one 5 minutes before its end. No Google library, because it is one signature and
  one request.
- The request is `POST https://fcm.googleapis.com/v1/projects/<project>/messages:send`:

```json
{
  "message": {
    "fid": "<installation ID>",
    "data": { "message": "<PushMessage as JSON>" },
    "android": { "priority": "HIGH", "ttl": "86400s" }
  }
}
```

- The documentation of FCM HTTP v1 reserves the data key `message_type` and not `message`. Read it again before the code,
  because this fact is from December 2026.
- Answers: `HttpResponse.toPushResult()` already has the rule. 404 with `UNREGISTERED` removes the device, and so must
  another 404 not do it, because it can be a wrong project. 401 gets a new access token and one more try. Quota (429)
  without `Retry-After` waits at least 60 seconds.
- Tests: the exact JSON and headers against the documentation, the JWT with a key that the test makes, each error code, a
  file with wrong permissions, no secret in the log. A local HTTP server takes the place of Google. trufflehog refuses a
  private key in a test, so generate it.
- The report says that nothing ran against Google.

# G. Integration, after A to F

- Owns `app/**`, `docs/src/SUMMARY.md`, `docs/spec.md`, `AGENTS.md`, and the changes below outside the push modules.
- Merge A to F. Run jscpd and `projectHealth`, and move what is there two times.
- `app/build.gradle.kts`: `implementation` for `:core:notify`, `:feature:notifications`, `:push:notifications`,
  `:push:work` and `:push:unifiedpush`, and `"fullImplementation"(project(":push:fcm"))`. The set of `PushTransport` is a
  Hilt multibinding, so the flavor `foss` has one and `full` has two. The task `checkFossDebugIsGoogleFree` and
  `FlavorTest` must pass.
- A Hilt module with one `AlertNotifier`, one `PushRegistrar` and one `PushInbox` as `PushEvents`, and
  `NotificationActions` with `sessions.userName(profile)` as the creator, as `SilenceFormLoader` uses it.
- `WorkSchedule.start` and `PushRegistrar.sync` at the start of the process. `sync` also after a change of a profile and
  after a login.
- `PushRegistrar.leave(profile)` before the sign-out and before the delete of a profile, with a limit of a few seconds, so a
  relay that is down does not stop the sign-out.
- `NotificationLinks` opens the app at the alerts of the group, behind the app lock. `NotificationSettingsKey` gets an entry
  in the settings.
- The status of the relay gets the number of devices from `DeviceStore.count()`, and the health screen shows it.
- `stackTest`: with the real `PushRegistrar`, `PushInbox` and `RelayDeviceRegistry` and an endpoint at the ntfy of the
  stack, fire an alert and read the notification from `FakeNotificationDisplay`. The model is `PushStackTest` of the relay.
- Tests: `ScreenGraphTest` for the settings, sign-out with and without the relay, a build of both flavors.
- Proof: `gradle check`, `with-stack gradle stackTest`, `nix run .#stack-test`, `nix flake check`, both APKs. A test on a
  phone with ntfy, with FCM and with the lock screen needs the owner. List the steps in the report.
