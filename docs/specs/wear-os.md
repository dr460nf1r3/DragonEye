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
| Widget     | A tile. The app has no Wear Widget of Wear OS 7, because its library is alpha.                             |

## 2. Reference sources

- Wear Compose Material 3 1.7.2 (Apache-2.0): The watch screens.
- Wear Tiles, ProtoLayout Material 3 1.6.2, 1.4.2 (Apache-2.0): The tile.
- Complications data source 1.3.0 (Apache-2.0): The complication.
- Complications rendering 1.2.1 (Apache-2.0): Only for the images of the complication in the tests. This is the last stable
  version. The library is deprecated since 1.3.0-alpha07 in favour of the Watch Face Format.
- `play-services-wearable` 20.0.1 (proprietary): The link, in `full` only.

## 3. Modules

| Module       | Type    | Content                                                                                                      |
| ------------ | ------- | ------------------------------------------------------------------------------------------------------------ |
| `core:wear`  | JVM     | The format of the messages, their limits, the rules of the phone for a request, the ports of both sides.     |
| `core:look`  | Android | Launcher icon, backup rules, and the colour, shape, icon and word of a severity, without a Material library. |
| `wear:phone` | Android | The phone side of the Data Layer. `app` has it as `fullImplementation` only.                                 |
| `wear:watch` | Android | The watch side of the Data Layer.                                                                            |
| `wear:app`   | Android | The watch application: alert list, alert detail, confirmation.                                               |
| `wear:tile`  | Android | The tile and the complication.                                                                               |

- `wear:phone` and `wear:watch` are the only modules of the feature with a Google library. One shared module
  would put both services into both APKs.
- `FlavorTest` checks that `foss` has no class of them, as it does for `push:fcm`.
- `build-logic` has the plugin `dragoneye.wear.application`, and `dragoneye.wear.compose` is the Wear variant of the
  Compose plugin.
- The watch application has the application ID of the phone app and is signed with the same key, which the Data Layer needs.

## 4. Data from the phone

- The phone writes one data item per profile: the counts by severity and the time of the data. With the app lock off,
  it also has at most 50 firing alerts with name, severity, summary, start, fingerprint and the state silenced.
  An item is smaller than 100 KB, which is the limit of the Data Layer.
- An acknowledged alert shows as silenced. A separate state would cost one request more per refresh.
- The source is an `AlertObserver` that the alert refresh calls. It has a time limit, because the refresh waits for
  each observer. `RefreshScope` is not the source, because it carries no alert data.
- `SurfaceState` has the field `hasWatch`, so that a watch alone keeps the refresh of the surfaces active.
- The phone marks the item as urgent. Without the mark, the Data Layer can hold an item for 30 minutes.
- The watch can ask for a refresh with a request. The phone answers with a new data item or with a reason:
  no network, login needed, server error. If Google Play services do not take the item, the answer says so (`NotWritten`), because
  the server is not at fault.
- The watch shows the age of the data. Data older than 30 minutes has a stale mark, as on the widgets.
- A change of the message format has a version number. A watch with an older version shows "Update the watch".
- The Data Layer can send the data through servers of Google, encrypted from end to end. The documentation page says this.

## 5. Watch application

- The start screen is the alert list of all profiles, each with the highest severity first. If more than one profile exists,
  each one is a group below its name. There is no choice of a profile, because it hid the alerts of the others.
- The detail of an alert shows name, severity, start, summary and at most four labels that say where the alert is.
- The detail has the actions "Acknowledge", "Silence 1h" and "Open on phone". With the app lock on, the list has
  no names, and the watch shows the counts and "Open on phone" only.
- The phone writes an action at once. After the answer "Silenced", the watch shows "Undo" for 10 seconds. The undo ends the
  silence of the action.
- A silence that covers more than 10 alerts is refused with "Confirm on the phone", because the watch cannot show them.
- "Open on phone" uses a URI link of the phone app, because Wear OS removes the extras of an intent.
- A failure shows the reason.
- The list uses `TransformingLazyColumn`, rotary input and the edge button of Material 3 Expressive.
- The empty state says that no alert fires, with the time of the data.

## 6. Tile and complication

- Both count the active alerts of all profiles. A tap opens the watch application.
- The tile shows the counts by severity and the name of the most severe alert.
- The complication has three types, and the watch face chooses one of them. A ranged value needs an upper limit, which a
  count of alerts does not have.

| Type                | Content                                                                                |
| ------------------- | -------------------------------------------------------------------------------------- |
| `WEIGHTED_ELEMENTS` | A ring with a part for each severity, the dragon eye and the total                     |
| `SHORT_TEXT`        | The dragon eye and the total                                                           |
| `LONG_TEXT`         | The name of the most severe alert as the title, and the counts by severity as the text |

| State               | Ring                       | Icon              | Total |
| ------------------- | -------------------------- | ----------------- | ----- |
| Alerts              | The colours of `core:look` | Dragon eye        | 14    |
| Alerts, and a doubt | The colours of `core:look` | Dragon eye        | 14?   |
| Only old alerts     | Grey                       | Dragon eye        | 14?   |
| No alerts           | Green                      | Check             | 0     |
| An old zero         | Grey                       | Dragon eye        | –     |
| No data             | Grey                       | Crossed-out phone | –     |

- Both read the data item. Only without any item, for example after the installation, they send a `Refresh` to the phone.

## 7. Actions and the locks

- The phone executes an action with the code of the notification actions (`NotificationActions`), which has the
  check of `ConfirmationGuard`.
- App lock on: the watch has no alert list and thus no action. An action that the user still starts with an old item gets
  the text "Do this on the phone", because the setting refuses it and not the state of the lock.
- App lock off, phone locked: the action is accepted when the watch has a screen lock and is unlocked. The watch states
  this in each action and each undo. The setting "Actions from the watch" turns this off.
- The phone accepts a message only from a node of the Data Layer, which Play services restricts to the same
  application ID and signature. It still validates each field and treats the fingerprint as untrusted input.
- The bridged notifications of the phone keep the rule of section 10 of the base specification: their actions that write are off on a locked phone by default.

## 8. Not included

- A standalone watch that logs in to Grafana by itself.
- A watch part for `foss`.
- Dashboards, charts and logs on the watch.
- Notifications of the watch application. The bridged notifications of the phone already appear on the watch, with their actions.

## 9. Tests

- Unit tests: encoding and versions of `core:wear`, the 50 alert limit, the stale rule, each refusal reason, the app lock rule.
- Robolectric tests of both sides against a fake Data Layer in `testing:fakes`, with a contract test.
- Screen images of the watch screens on a round device, small and large, and of the tile.
- `nix run .#emulator -- wear` starts a watch with a Wear OS system image (`android-wear-signed`) in its own SDK
  composition. A pairing test of two emulators is not possible, because the phone image has no Play Store.
- No test covers a real Data Layer. The page [Test on a real watch](../src/watch-test.md) has the steps for the sync, the
  actions and the tile.
- User documentation: a page "Watch" with images.

## 10. Release

- The release has a third APK `dragoneye-<version>-wear.apk`, named like the APKs of the flavors. The user installs it
  with adb, because neither the phone app nor an F-Droid client can install to a watch. The page "Watch" gives the steps.
- The job `Release build` builds it two times and compares the files. The job `Sign` signs it with the key of the
  phone app, in the same step, and the checksums and the attestation cover it. There is no new secret and no new
  environment.
- The Data Layer needs the same application ID and signature as the flavor `full`. The watch app reads the ID and
  the version from the build script of the phone app. The Gradle check `checkWatchMatchesPhone` compares the merged
  release manifests, an architecture test refuses a signing configuration in a build script, and
  `scripts/sign-release.sh` checks the ID, the version and the certificate of the signed files.
- The two apps have the same ID and the same `versionCode`, so Android on a phone can take the watch app for an
  update of the phone app. The release scripts thus refuse a phone APK with the watch feature and a watch APK without
  it, and the page warns the user.
- The F-Droid repository does not have the watch app. One package cannot have two APKs with one `versionCode`, and a client
  would offer the file to phones.
- After a new version, and one time after an update, the phone app shows the name of the file for the watch. Only
  users with a watch that has the app see this. The changelog has no such text, because it would be the same in each
  release.
- No automatic test starts the release build of the watch app after R8. The page "Test on a real watch" has the steps.

## 11. Build and test tools

- `dragoneye.application.base` has what both applications share: SDK levels, R8, version code and Hilt.
  `dragoneye.android.application` adds the flavor check and the baseline profile, and `dragoneye.wear.application` adds
  the Wear variant of the Compose plugin.
- The watch application has no application ID and no version of its own. Its plugin reads both from
  `app/build.gradle.kts`, which `scripts/release.sh` writes, so the two APKs cannot differ.
- The launcher icon is in `core:look`, because both applications show it and `DrawableTest` refuses a copy. The backup
  rules are there too, so both applications exclude the same files.
- `wear/phone/lint.xml` has one exception of Android Lint. Google Play services starts `WatchRequestService` and
  has no permission for it, so `ExportedService` cannot be satisfied. The base class of the service refuses each other
  caller. `PhoneEventService` of the watch has the same rule and needs no exception, because Android Lint knows its actions
  and not the one of a request.
- The watch finds the phone by the capability `dragoneye_phone` and not by its connection, because a connected phone can
  be without the app. A keep file protects the capability from the resource shrinker.
- `kotlinx-coroutines-play-services` connects the tasks of Google with coroutines, so no module needs its own code for it.
- The watch emulator has the API level of the phone emulator (37.2, Wear OS 7.1), so both images change with one version.
  Only a real watch covers Wear OS 6. `avdmanager` describes each display as a square, and `scripts/emulator.sh` corrects
  this.
- One command starts both emulators. It thus downloads both system images, about 1.3 GB more for a person who only
  wants the phone.
- The tile images come from a JVM test. `TileRenderer` of `tiles-renderer` draws the layout into a view under
  Robolectric with native graphics, and Roborazzi compares this view. An image does not show what the system of a watch
  adds, for example the font of the watch maker.
- The `DeviceParameters` of such a test must have the font scale. Without it the scale is 0, and the renderer draws a large
  number of `Typography.NUMERAL_LARGE` with an infinite size, so the number is missing from the image without an error.
- The scroll bar of a watch list fades with time, so an image of the first frame changes between two runs. `watchPicture`
  moves the clock of the test by 5 seconds before it takes the image, and the scroll bar is thus never in it.

## 12. Shared parts

### Data

- An item has a version number next to its content. One number is enough, because each side compares it with its own: a
  higher one means that this side needs an update, and a lower one that the other side needs it. The watch thus shows
  "Update the watch" or "Update the phone". A field with a default does not change the number, because the reader
  ignores what it does not know. Each other change does, also a new constant of an enum, because an older app cannot read it.
- The version is 2. The suppressed alerts could have been a field with a default, but an old watch would ignore it and go on to say
  "Alert is over" about an inhibited alert. A watch that says "Update the watch" is right. The answers "Clocks differ" and
  "Phone could not send" also need version 2. `WatchFormatTest` has the names of all constants next to the number.
- The phone sends the labels `instance`, `host`, `service`, `job`, `namespace`, `pod`, `device` and `mountpoint`, at most
  four of them. A value with `://` is not sent, because it can be the address of a server. In a name and in a summary, `…`
  replaces such an address.
- The hosts of Grafana, the relay and the identity provider of the profile do not leave the phone. `OwnHosts` does not look for the
  spelling of the settings. It decodes each word until nothing changes (percent, also more than one time, the escapes of JSON and
  of a shell, HTML entities, quoted-printable, Base64 with both alphabets and with or without padding), makes wide letters normal, removes invisible characters, and compares each name in
  its ASCII form and each IPv6 address with all of its groups. A pattern for each spelling would always miss the next one.
- The whole word goes and not only the host, because nobody can say where an encoded address ends. A word of which the decoders
  can make more than 64 forms goes too, because nobody knows what it says. A subdomain of the host goes as well.
- Single letters with spaces between them are one word, and so are two names with a dot between them that has a space on both
  sides. All of these letters go, also one that stands before or after the host.
- An IPv4 address is compared as four decimal numbers. One number for the whole address and hexadecimal or octal parts are the
  same address, as in a URL. The forms with two or three parts, for example `10.1` for `10.0.0.1`, can also be a version or a
  measured value. They only count with a port or after `//` or `@`.
- The search reads the first 4,000 characters of a text, and the last word of them does not go to the watch. A summary can have
  any length, and without this limit the time of the search would grow with its square.
- Some spellings stay unknown, and this is a decision. A hash of a host cannot be decoded, and only somebody who already
  guesses the host can compare it. The search also has no decoder for each other encoding, for example Base32 or hexadecimal
  text, and does not join a host that spaces cut into longer parts.
- A host of one word, for example `grafana`, is often the name of a program too. In a name and a summary it is thus only removed
  with its port or after `//` or `@`. Without this rule, the watch could not say which program has a problem. A profile whose name is such a host has only a number on the watch.
- A name has at most 100 characters, a summary 200 and a value of a label 60. With these limits, 50 alerts are smaller
  than 100 KB, also with Chinese text, which needs three bytes for each character.
- Active alerts come before silenced ones, and in both parts the highest severity is first. The item has the total,
  so the watch can show "50 of 73".
- An inhibited or muted alert is not in the list, because nobody can act on it. The item has the number of them and their
  fingerprints, so the watch does not say that such an alert is over. With the app lock on, the item only has the number.
- The fingerprints are one text in Base64 with 8 bytes for each of them (`PackedFingerprints`), and they get all the space that the
  alerts leave. This is enough for at least 500 with the longest texts, and for several thousand with usual ones. For an alert
  that has no space, the watch says "Not all alerts". The limit of the Data Layer makes this necessary.
- The text is in the field `suppressedIds`, which needs no new version. If only one of the two apps has it, the number of
  suppressed alerts is higher than the number of known fingerprints. The watch then says "Not all alerts" and never "Alert is over".
- The item says in `isAppLocked` whether the app lock is the reason for missing names. After the lock is turned off, the names
  come with the next answer of the server, and until then the watch says that the phone has not sent them. The field has a
  default, and the watch has the same text for unknown and for no lock, so this field alone needs no new version.
- With the app lock on, the item also has no name of the profile. A change of the lock writes all items again at once and
  does not wait for the next refresh.
- The Data Layer is the only store. `WatchPublisher` has no copy of what it wrote. The Data Layer gives no event for
  equal bytes, so the time of the data is a part of the item, and an item with the same alerts is written again only
  after 10 minutes. This saves the battery of the watch.
- `Reading`, `Dated`, `ReadProblem` and the limit of 30 minutes are in `core:model`, because the widgets and the watch
  have the same rule. A tile needs the time at which the data becomes old, so `WatchAlerts.currentUntil` gives it.

### Actions

- The phone writes the silence at once and answers as soon as it knows the end, as the notification actions do. The refresh of
  the alerts comes after the answer. It does not wait for the time of the undo, because that would lose
  the action without a notice if the process of the phone ended in this time, and a failure would show late.
- An undo ends the silence that the action made, with `NotificationActions.undo`. There is nothing else to restore, because an
  action only changes an active alert, which includes `UNPROCESSED` as in the alert list, and always makes a new silence. Alertmanager keeps the expired silence in its list.
- The phone accepts an undo until 15 seconds after the write, which are the 10 seconds on the watch and 5 seconds for the way
  of the answer and the undo. After that the answer is `TooLate`, and the silence stays.
- An action has the time of the watch at which it was sent. The phone accepts it for one minute before and after its own time,
  and refuses it without a time. The watch then says "Clocks differ". A copy of the same bytes thus cannot make a silence again
  later. An undo needs no time, because it only ends the silence of a known action.
- The phone keeps the ID of each accepted action for as long as its time is valid, and refuses a known ID. The IDs are in the state
  file of the surfaces, so they are also known after a new start of the process. If the file cannot be written, the answer
  is the refusal `NOT_SAVED` and nothing goes to the server, because the phone would not know a copy of the message.
- The phone keeps the silence of an action in memory, and the undo only names the action. The watch thus cannot end any other
  silence. If the process of the phone ends in this time, the undo gets the answer `TooLate`.
- The phone changes one thing at a time. An undo that arrives while its action still writes waits for it.
- A write without an answer, `StackError.AnswerLost` or no end within 8 seconds, gives the watch the answer `Unknown`. This
  counts for an action and for an undo. The phone does not repeat the write and refreshes the alerts, and the watch offers
  neither the same action nor an undo until it has data from after the end. A message that arrives a second time writes nothing.
- If the alert needs no action, the answer says why: it is over, silenced already, or suppressed.
- The watch must have a screen lock and be unlocked for each action, also if the phone is unlocked. The phone thus does not
  need its own lock state for the decision.
- The phone checks the lock of the watch, the app lock, the setting and the profile before an action, and again before its undo.
  `Undo` thus has the state of the lock too.
- The limit of `ConfirmationGuard` is the one of the profile, which is 10 by default. Above it, the answer is "Confirm on
  the phone", and nothing is written.
- With the app lock on, a request for a refresh is still permitted, because the counts are.
- After an action, the phone refreshes with the rule of the notification actions. This rule is `refreshAfterAction` in
  `core:notify`.
- "Open on phone" has the URI `org.dr460nf1r3.dragoneye.watch://alerts/<profile>/<fingerprint>`. The phone accepts only a
  profile that it knows and a fingerprint of 16 hexadecimal digits.

### Look

- `SeverityPalette` of `core:look` has the colours of the severities. Each application gives it the roles of its own Material
  library, so the colours cannot differ and no APK gets both libraries. An architecture test checks the second part.
- A severity has the same shape as on the phone: a diamond is critical, a triangle is a warning, a rounded square is an
  information, a circle is a good state and a flat hexagon is a neutral state. The word for the severity is next to the mark.
- The shapes on the phone are the ones of `MaterialShapes`, which only the library of the phone has. `core:look` thus has
  one drawable for each of them, which the application and the tile of the watch show with a tint. The paths come from the
  polygons of the library. `SeverityOutlineTest` in `core:ui` draws both and compares them, so a new version of the library
  cannot change only the phone.
- The icon fills half of the mark, on the phone and on the watch (`MARK_ICON_SHARE`). A mark has 32 dp on the tile and
  26 dp in the application, because a larger one breaks the word "Warnung" on a small display with the largest font.
- Type and spacing roles are not shared. The margins of a round display are a share of its width, and Compose for Wear OS
  has its own type scale for it.
- The brand colours are not shared either. The watch uses the colours of the watch face, as the phone uses the ones of the
  wallpaper by default.

## 13. The phone side

### Link to the watch

- `WatchItems` is the only way to the items. It has one lock and one time limit for all its callers, so a task of Google Play
  services that never ends cannot stop a sign-out. A limit for each caller would leave a gap when a new caller comes.
- A write that fails is a debt. `Debts` has both kinds, the updates and the removals, and `WatchDebts` keeps them in the state file
  of the surfaces, with the ID of the profile and without a name or an address. They are thus known after the end of the process.
- An update is an answer of the server that did not get to the watch, also after a time limit. `WatchFollower` reads and
  writes its profile again after 1 second, and then with longer pauses up to 15 minutes. It also does this at the start of each
  process. Without this, the watch could say "No active alerts" until the next refresh, because the old item is complete. A
  phone without a watch has no such debt. The debt starts when the write fails, which needs at most 4 seconds. If the process
  ends in this time, or does not start again, the next refresh in the background corrects the item.
- A removal is content that must go while its item can be neither emptied nor deleted. The next change settles it
  first. The debt also has the reason that the watch then shows.
  After a new Grafana URL and the end of the process, nothing else knows that the item has the alerts of the old server. The item
  has no mark of its server, because each mark that the phone can compare also lets somebody test a guess of the address.
- `DataLayerOutlet` only reads and deletes the items of the own node. A watch can have two phones, and the Data Layer shows
  the items of both.
- The phone answers a request only if its sender has the capability `dragoneye_watch`, connected or not. Another node, or a
  phone that cannot ask Google Play services for its watches, gives an answer without content. The watch shows this as no
  answer. `wear:watch` thus must declare the capability, or nothing works.
- The answer goes to the watch as soon as the end is known, and the refresh of the alerts comes after it. Google Play services
  do not keep the process alive for this part. If Android ends the process, the next refresh corrects the item.
- A defect during a request ends the request with an answer without content, and not the process of the app.
- `WatchInitializer` follows the settings from the start of the process, as `SurfaceInitializer` does. `app` thus has no code
  that only `full` needs.
- `WatchPresence` sets `SurfaceState.hasWatch` and gives a new watch all profiles at once. If Google Play services do not
  answer, the last known state stays, and the app lock still removes the names.
- The manifest has no filter for `CAPABILITY_CHANGED`. It would start the process each time that a watch connects. A process
  that runs sees a new watch by its listener. A process that does not run starts with each request of the watch, and then
  writes the items of all profiles.

### End of the content

The content of an item must not outlive its user, because the Data Layer has it also while the watch is away.

| Event                      | Item after it                                  | How                                       |
| -------------------------- | ---------------------------------------------- | ----------------------------------------- |
| Sign-out                   | No content, problem `SIGNED_OUT`               | `WatchItems.forget`                       |
| The session ends by itself | No content, problem `SIGNED_OUT`               | `WatchItems.forget`                       |
| Another Grafana URL        | No content and no problem, then the new alerts | `WatchItems.forget`                       |
| The profile is deleted     | No content, and then no item                   | `WatchItems.forget`, then `WatchFollower` |
| The app lock is turned on  | Only the counts                                | `WatchFollower`                           |

- The item stays without content instead of a deletion. The watch and the tile can thus show "login needed" and do not take it
  for a missing phone, which is the state without any item. A deletion is only for a profile that does not exist.
- The contract is `ProfileData` in `core:model` (section 4.7 of the base specification). `WatchItems` implements it, so there
  is no second mechanism, and `foss` has no implementation. The end of a profile never waits for the watch, because a
  deletion that Google Play services did not do is a debt.
- An answer that arrives late does not bring the content back. `WatchPublisher` asks for the login and compares the Grafana URL
  at the time of the write, as the widgets do. `ProfileLogins` in `core:model` gives this answer.
- `SessionEnds` sees a session that ends by itself at once while the process runs, and else at its next start.
- A sign-out waits at most 2 seconds for Google Play services. If they do not answer in this time, the next read of the alerts
  removes the content. The next start of the process does it too and needs no answer of the server, because `WatchFollower`
  compares each item with the logins.
- "No item" and "not readable" are different answers of `WatchOutlet`. If the phone cannot read its items, a sign-out deletes
  the whole item instead of its content. A start of the process then deletes the items of the profiles without a login, and with
  the app lock on all of them, and reads the alerts again.
- A failure of the network keeps the last content with its age. If the phone cannot read the last content, it writes nothing for
  the failure. A refusal of the server (status 403 or 404) removes the content, also if the phone cannot read it.

### Link into the app

- The address of `PhoneTarget` is one more `Link` of `app`, so it waits for the app lock as each other link does.
- Its screens open above the open ones, as the ones of a notification. Each app and each web page can open the address, and it
  must not discard a form that the user fills in.
- An alert opens above the alert list, so the way back leads to the list.
- The filter for the address is in the manifest of `full` only. `Link` is in both flavors, because `core:wear` has no code of
  Google and one navigation is less work than two.
- The redirect of a login and the address of the watch arrive with the same action. `loginRedirect` ignores the address of the
  watch, because an unknown redirect ends a login that waits for its browser.

### Setting

- "Actions from the watch" is a section of its own next to the lock screen and applies to all profiles. It is on by default.
- The section is visible only while `hasWatch` is true. `foss` never sets this, so it needs no check of the flavor.
- With the app lock on, the switch is off and disabled. The choice of the user stays, as for the lock screen.

## 14. The watch side

### What the watch knows

The watch says "No active alerts" or "Alert is over" only if it knows. `WatchState` in `core:wear` is a sealed type with a case for each
kind of knowledge, and `WatchState.words` in `wear:tile` is the only mapping of it to texts. The mapping has no `else`, so a new
case does not compile without a text. The list, the screen of an alert, the dimmed display, the tile and the complication use it.

| State                        | List, tile, complication, dimmed display            | Open alert that is not in the data           |
| ---------------------------- | --------------------------------------------------- | -------------------------------------------- |
| `Missing`                    | Nothing from the phone                              | The same                                     |
| `UpdateWatch`, `UpdatePhone` | Update the watch, update the phone                  | The same                                     |
| `Unreadable`                 | Watch error                                         | The same                                     |
| `NotRead`                    | Alerts not fetched, or the problem of the phone     | The same                                     |
| `Old`                        | The old counts. An old zero has no number: Old data | Old data                                     |
| `Incomplete`                 | The counts, and in the list "Not all alerts"        | Not all alerts, or suppressed                |
| `Active`                     | The counts                                          | Over, suppressed, or names missing or hidden |
| `Empty`                      | No active alerts                                    | Over, suppressed, or names missing or hidden |
| `ProfileGone`                | It does not occur                                   | Profile is gone                              |

- `PhoneData.statesOf` gives one state for each profile. The profile with the worst active alert is first, and the others keep an order
  that does not depend on the phone. The list has a group for each state. An item that is missing or broken has a state too, `NotRead`
  without `alerts`, and its group has the name "Another profile".
- The dimmed display, the tile and the complication have no space for each profile, so `WatchOverview` puts the states together:
  - The counts are the sum of all profiles, also of the old ones.
  - `doubt` is the first state in the order of the list whose alerts of now the watch does not know. These surfaces must show the
    doubt, and they never say "No active alerts" with one.
  - The counts are only old if none of them is from current data. The time is the one of the oldest answer.
- `Empty` also counts for a profile with only silenced or suppressed alerts. "No active alerts" is true for it on each surface, and
  the list has the silenced alerts below this title. "No alerts" would be wrong.
- The mapping is in `wear:tile`, because `wear:app` depends on this module already. Its strings are there too.
- `WATCH_CASES` of `testing:fakes` has the data and the text of each case. `TileCasesTest` and `AppCasesTest` run all surfaces with
  it, and `WatchStateTest` fails if a case of `WatchState` is not in the table. There are two tests and not one, because the
  surfaces are internal to two modules.
- A failed read of the Data Layer is not an empty one. The watch keeps the last data, marks it as old with the text "Watch error",
  and reads again after 1 second, and then with longer pauses up to 1 minute. The last data is only in memory.
- The phone always has an active profile. If no item says that it is the active one, an item is missing.
- The table is about one state. With several profiles, "No active alerts" is in the list as often as there are profiles in the state
  `Empty`. `AppCasesTest` counts them.
- An open alert belongs to its profile. It stays on the screen if the phone changes the active profile, and its actions go to its
  own profile.

### Link to the phone

- The watch waits 20 seconds for an answer. The phone needs at most 16 seconds, and Google Play services wait for a minute. After this time, and after each
  other failure, the reply is `NoAnswer`, because the phone can still do what the watch asked for. The watch never sends an
  action again by itself.
- `PhoneEventService` runs for each change of an item, also while the app is closed. It calls each `PhoneDataObserver` of
  `wear:watch`. `wear:app` connects this set with `wear:tile`, so the tile does not depend on a Google library.
- The watch has no file and no database of its own for the alerts. They are only in the Data Layer.
- If the user removes a profile on the phone, the phone deletes the item, and the Data Layer deletes it on the watch.
- If the user removes the app of the phone, nobody is left to delete the items. The watch does this itself when no phone
  declares the capability `dragoneye_phone` any more. A phone out of reach still counts as a phone with the app. No
  documentation says what Google Play services do with the items in this case, so this needs the test on a real watch.
- The manifest filter for a changed capability has no path, because the documentation does not say which path such an event
  has. The code compares the name instead.

### App

- Each screen is a `TransformingLazyColumn`, also a short one, because no text of some lines fits on a small round display with
  the largest font. The crown scrolls it. The main action of a screen is its edge button: refresh, acknowledge, undo or
  close. A label that is too long for the edge button becomes smaller instead of breaking inside a word.
- The library makes the label of an edge button pale if the list leaves it less than 44 dp, and it stays so without a scroll. If at
  least 30 dp are free, `WatchList` thus gives the button 44 dp, and the difference comes from the gap above it. With less space
  the button is not there until the user scrolls, because it would be an area without a label. `WatchListTest` looks for the
  button and measures the contrast of its label for many heights of a list.
- The predictive back of the platform closes a screen (`rememberSwipeDismissableSceneStrategy`). The open screens are only
  in the memory of the process, so no file on the watch names an alert.
- The colours come from the watch face (`dynamicColorScheme`). The palette of the severities is the one of `core:look`.
- `PhoneData.Missing` does not say whether the phone is away, has no app or has no profile. The watch has one text for all
  three. The request that follows knows more. While it runs the screen says "Phone is working", and after a failure it has
  the reason, for example "No phone" or "Update the phone". TalkBack says each of them, also after a refresh of a list. There the
  edge button has the reason too, because the text at the top can be out of sight. The edge button sends the request again. The answer that the
  phone has no profile is no failure and keeps the text for all three.
- The app always sends a `Refresh` without a profile, and so does the tile when it opens without any item. The phone then reads
  the alerts of all profiles. If one of them fails, the answer is its failure, and the others still get their items. The profile is
  nullable instead of a second type of request, so the format has one refresh and the phone one path for it. The tile waits at most 2 seconds for them, because the system waits for
  the tile.
- An answer without content is `NoAnswer` and not a refusal. The phone gives it to a node that it does not know, but also after a defect
  during a request, and the change can be saved then.
- An item without content shows its reason, for example "Signed out". An open alert disappears with it.
- The app asks for new data when the user opens it, if the data of a profile is older than a minute or its last attempt failed. A
  failed request keeps the old alerts on the screen, with their age and the reason. A refusal of the server
  removes them.
- With one profile, the list has no name of a profile. With several, the heading of a group has the name, and below it the age of the
  data or the reason why there is none. Both are one element for TalkBack, because "As of 10:08" alone does not say whose data it
  is. The gap above the name is larger than the one below it.
- With the app lock, the profiles have numbers in the order of their IDs, so a number stays when another profile becomes the
  first one. The reason and "Open on phone" are one time at the end of the list. The button opens the first profile without names.
- The key of a row is the URI of its `PhoneTarget`, which has the profile and the fingerprint. Two profiles can have an alert with the
  same fingerprint, and a list with two equal keys stops the app. Each tap gives the `PhoneTarget` of its row.
- `PhoneEnd.isOfOneProfile` is true for the ends that come from the server of a profile: signed out, not reachable, server error. The
  phone writes them into the item of the profile, so with several profiles only its group shows them. The other ends are about the
  connection. They are one time at the top of the list, and the edge button has them for TalkBack.
- Only the package `wear.app.look` uses the Material library of the watch. The other packages take their parts from it, and the
  detekt rule `UnsharedWearComponent` refuses a direct import.
- With the app lock, an open alert closes its content at once when the new item arrives, and only the counts stay.
- Each action has a screen of its own, which shows the answer. The user can leave it, and the request goes on. An answer
  that comes later does not open the screen again.
- TalkBack says each state of this screen without a touch: that the phone works, and then the result. The titles are polite
  live regions.
- The undo offer starts with the answer `Silenced`. A ring at the edge of the display shows how much of the time is left,
  because a number in the button does not fit in German with the largest font. The ring takes the place of the clock and
  ends at both sides of the button. TalkBack reads the seconds at the ring.
- `ScreenScaffold` shows the clock again 2 seconds after the last scroll, also above the text of a scrolled list. Each list
  thus removes the clock as soon as its first part is more than 18 dp away from its place. This is the height of the
  line of the clock, and the library has no role for it. `watchPicture` and
  `WatchListTest` fail if a text is in the space of the clock.
- After a lost answer (`Unknown` or `NoAnswer`), for an action or for an undo, the alert has no action until the watch has
  data from after the end of the request. The only offer is to open the alert on the phone. Newer data alone is no proof, because
  the phone reads the alerts and writes an item before it sends the silence.
- The watch then sends one `Refresh` with the ID of the action, which changes nothing on the server. The phone waits for an action
  that still runs, and does not start one with this ID any more. It reads the alerts and answers with the time from which data has
  the end of the action.
- For a write with a known end, this is the time of the new data. A write that the phone stopped after 8 seconds, or whose answer
  was lost, can still get to Alertmanager. The data proxy of Grafana gives up after 30 seconds by default, so the time is then
  30 seconds after the phone stopped to wait. If the process of the phone ended after the action, the new one only has its ID and
  answers with 30 seconds from now. The watch sends one more `Refresh` when this time is over.
- An administrator can set a longer time limit in Grafana (`[dataproxy] timeout`), which the phone does not know. A write that
  needs longer can then come after the mark is gone. This is a limit of the design.
- If the answer to the `Refresh` is lost too, data ends the doubt when it is 113 seconds newer than the request (`ENDS_WITHIN`): one
  minute for the two clocks and the way, 15 seconds for a late undo, 8 seconds for the write and 30 seconds for Grafana.
- A silenced alert has no action, because the phone would answer `NothingToDo`.
- The watch always sends the state of its screen lock and does not decide itself, so the rules are in one place.
- A failed refresh has the text "try again", because it changes nothing. A failed action never has it if the phone could
  have done it.

### Ambient mode

- Wear OS 6 keeps each app on the dimmed display if its target is SDK 36 or later. Everybody near the user can read it, so
  the app does not leave its normal screen there.
- The dimmed display has the counts by severity and the time of the data, as with the app lock. With several profiles, the counts
  are the sum. If there is a doubt, its reason is below the counts, unless the time says already that the data is old. It has no name of an alert or
  of a profile and no button. The text is grey, and no area is lit, because the display could burn in.
- It changes only when Wear OS wakes the app for it, which is about one time in a minute. New data waits for that.
- The open screen comes back when the user looks at the watch again. If the data is older than a minute then, the app asks for
  new data, as at a start.
- The ring of the undo is not on the dimmed display. The time of the undo goes on, and the undo works again after it if some
  time is left. If the watch slept, its own time can be too long. The phone then answers `TooLate`, so the limit stays the one
  of the phone.
- The result of an action has its haptic also on the dimmed display, one time.
- `rememberAmbientModeManager` of Compose for Wear OS does the work. It needs the library `wear-sdk` of the system. Without the
  library the app starts without an ambient screen. Robolectric does not have it either, so only a watch can prove the
  connection to the system.

### Tile and complication

- Both count the alerts of all profiles, and the tile has the title "Alerts". A surface with one profile would hide a critical
  alert of another one.
- The system changes the tile to the old content by itself. Each profile becomes old at its own time (`WatchAlerts.currentUntil`),
  so the timeline of the tile has one more entry for each of these times.
- The complication has no timeline. The watch face of a Pixel Watch 4 crashed after an update to a version that sent one with an
  entry for each profile (`View#loadTimedTexture: startTime is later than endTime`). The library cuts the times to full seconds,
  so two profiles that the phone read in the same second gave an entry with the same start and end. Without a timeline,
  the watch face gets no time at all, and it does not crash any more. That this entry caused the crash is likely, but not proven.
- If the watch does not know the current alerts of a profile, for example because it is signed out, the counts have a doubt.
  The complication then has a question mark after each number and says the reason in its description.
- An old tile says "Old data" and has the date and the time of the last answer. It has no name of an alert, and without an
  alert it has no green mark. An old complication has a question mark after the number, for example "12?", and a
  grey ring.
- After a failed read of the watch, the tile waits at most 2 seconds for the next one.
- Without data the tile gives the reason in one line, and the complication has a dash. A tap opens the app, which says
  more.
- A count over 999 is "999+", because a short text has at most seven characters.
- `ComplicationContent` is the only decision about what the complication says. The three types only choose from it.
- A severity gets at least 8 % of the number of alerts as its weight. Without this, one critical alert next to 300 warnings
  would not be visible in the ring.
- The title of the long text is the name of the most severe alert, and "Old data" if all counts are old. Without the names, it
  is the reason of a doubt, or there is no title.
- The question mark of the long text is at each number and not at the end, because a watch face can cut the end.
- The colours of the ring do not say anything to a screen reader. The description of each type thus has the counts by severity.
- Each icon has an `ambientImage`, because a watch face can show no icon on the dimmed display without one. The one of the
  dragon eye is an outline, because a lit area could burn in. The check and the phone consist of thin lines, so they use the
  same drawable.
- The watch face sets the font, the size and all colours except the ones of the ring. A face in the Watch Face Format can change
  these too, and it needs version 2 of the format for the ring. The reference images `Complication_*` come from the renderer of
  the library, which draws the text of the wide type above its title.
- `wear:watch` has no empty default for the set of `PhoneDataObserver`. The watch app does not build if nothing updates
  the tile.
- The watch asks for an update of both when an item of the phone changes. The phone writes the same content at most every
  10 minutes, so the watch does not limit this again. The system also asks the complication
  every 10 minutes, so it marks old data up to 10 minutes late.
- The preview of the tile is a copy of the reference image `AlertsTile_large`, scaled to 400 × 400 px.
