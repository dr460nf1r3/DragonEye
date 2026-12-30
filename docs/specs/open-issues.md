# Open issues

This is the list of the known issues of the app and its [follow-ups](README.md). Remove an entry in the commit that corrects it.

- **High**: wrong or lost data, a wrong statement about an alert, or a crash.
- **Medium**: a function fails in a case that a user can meet.
- **Low**: a small defect of the display, or a case that is rare.

The section [Not verified](#not-verified) has what no test on the JVM can show.

## Loki logs

- **Low** `core:model` `VisibleText.kt`: two names can still look equal if they have letters of different scripts with the
  same picture, a joiner or a variation selector where an emoji or a script needs it, or if they only differ behind the
  cut and have the same length.

## Wear OS

- **Medium** `core:wear` `WatchPublisher.kt`: the app remembers only in memory that an update did not reach the watch. If the process ends
  first, the watch shows the old alerts until the next refresh. After 30 minutes it marks them as old.
- **Low** `core:wear` `OwnHosts.kt` and `TextDecoder.kt`: the search for the host of the profile in a text for the watch does not find a host in
  Base64, in a hash, with spaces between its letters, or an IPv4 address as one number. A host of one word such as
  `grafana` is only found with a port, `//` or `@`.
- **Low** `core:wear` `WatchActions.kt`: if the phone stops a write after 8 seconds and the server still runs it later, a refresh between
  the two can remove the mark _No answer_ too early.
- **Low** `core:wear` `WatchContent.kt`: with more than 300 suppressed alerts, the watch says _Not all alerts_ for the others.
- **Low** `wear:app` `WatchList.kt`: if there is less than 30 dp of space, the button at the edge has no label until the user scrolls.

## Annotations

- **Medium** `data:prometheus` `ProxyAlertStates.kt`: if more than 500 alerts were active in the time range, one that is
  firing can be missing, because Prometheus chooses the series that it returns. The app shows a notice.
- **Low** `core:chart` `EventMarks.kt`: the marks appear after the chart when a dashboard opens, so the height of the plot
  changes one time.
- **Low** `feature:silences` `SilenceFormViewModel.kt`, `SilenceListViewModel.kt`: each write (save, extend, end, undo) ends if the user
  closes the screen before the server answers. The server can have the change, and no message says so.
- **Low** `core:ui` `LabelChips.kt`: shows the labels of the server without the rule for hidden signs.

## Panel types

- **Low** `core:chart`: the panel types `logstable` and `annolist` have a tile that says that the app does not support them.
  The app has the annotations that `annolist` needs, so this type can be added.
- **Low** `core:diagram` `FlameRows.kt`: in a flame graph, TalkBack has actions only for the five widest calls of a row.
- **Low** `architecture-tests` `NoticeTest`: the test does not find a ported file that has no origin line and no entry in
  `NOTICE.md`.

## Dashboard variables

- **Low** `core:dashboard` `EventQueries.kt`: an annotation query that cannot have an ad hoc filter runs without it, and no
  notice says so.
- **Low** `core:dashboard` `PanelLinks.kt`: a value with the format `raw`, or a value in a title, can contain a `${__value}`
  reference. The second phase then fills it in.
- **Low** `core:chart`: the cells of the heatmap and the histogram offer no links, and the links of an XY point have no
  test of the screen.

## Offline state

- **Medium** `feature:settings` `ProfileFormViewModel.kt`: if the phone cannot write the new address after the sign-out that it
  needs, the form of the active profile closes without the message _Not saved_.
- **Medium** `core:device` `KeySetFile.kt`: if Android loses the master key of the Keystore, the app works again only after
  _Clear storage_ in the settings of Android.
- **Low** `core:auth` `VaultSessions.kt`: a sign-out while the phone cannot read the login deletes the login later, but does
  not revoke its token at the server.
- **Low** `core:dashboard` `LiveDashboardRefresh.kt`: the refresh in the background reports an error for a dashboard that only
  has panels without a query that the app can run. It also does not read the annotations.
- **Low** `core:model` `ReadingRules.kt`: after a refusal of the server (status 403 or 404), a widget and the watch keep the last
  value and mark it as old, while a screen removes it.
- **Low** `core:ui`: in German, an age inside a sentence can start with a capital letter, for example _Seit 11:48, Vor 12
  Minuten_.

## Not verified

These items have no proof, because they need a device or a service that the test stack does not have:

- The single steps of [the watch test](../src/content/docs/watch-test.md), for example the actions from the watch, the tile and the
  complication. What Google Play services do with the items after the phone app is removed is not documented. No automatic
  test starts the release build of the watch app after R8.
- The look of the complication on the watch faces of Google, Samsung and other manufacturers. The reference images come from
  the renderer of the library, and a watch face can change the font, the size, the order of the lines and the colours.
- The crash of the watch face of a Pixel Watch 4 with the complication of 0.3.0. The cause is likely, but not proven
  ([Wear OS tile and app](wear-os.md#tile-and-complication)).
- TalkBack, the haptics and the gestures are only tested as semantics on the JVM.
- The regular expressions for hidden signs, dashes and accents ran on the JVM. Android compiles them with ICU, which can
  read a class of characters in another way.
- The refresh in the background with the real WorkManager and the energy saving of a phone. The tests run its work directly.
- The kept data on a phone: the Keystore of its hardware, the time until the kept alerts are visible after a start in
  airplane mode (the goal is one second), a Wi-Fi network without internet, a VPN that is off, and a network with a
  sign-in page. It is not known if Android reports the sign-in page before the first request fails. If it does not, the
  words of the message change when the report comes. The end-to-end test covers the airplane mode in an emulator.
- The limits of the kept data (16 MiB for an entry, 64 MiB for all) come from generated data and not from a real stack.
- The scroll on a device: the log screen with 10,000 lines, a heatmap with 250 × 160 cells, and a dashboard with many panels.
- The live tail on a phone: a log with 100 lines per second, the change between Wi-Fi and mobile data, the battery for 10
  minutes, the screen that stays on, and TalkBack. A nginx without the headers for WebSockets, and a connection that stays
  open until the time limit of Loki, are only tested with the answers that Loki and Grafana give.
- A login with another OIDC provider than Authelia, also with GitLab and the redirect URI with two slashes (section 4.1 of
  the [specification](../spec.md)).
- A push through a real UnifiedPush distributor, and the notification actions on the lock screen of a phone. It is not
  known if push services other than ntfy accept a VAPID signature without a contact address.
- The look of the Live Update of a silence, and how late WorkManager starts it in Doze.
- The F-Droid repository on GitHub Pages.
- The installation and the update with an F-Droid client and with Obtainium, and the login while both flavors are installed.
- The memory of the relay (`-Xmx128m`) with 1,000 devices that have matchers.
- The baseline profile, which needs a recording on a device.

## Verified on devices

These items work on a real phone, tested by hand on 2026-12-29. No automatic test covers them:

- The app runs.
- The watch app runs, and data goes through the real Data Layer.
- The OIDC login with Authelia.
- A push through Firebase.
- The release.
