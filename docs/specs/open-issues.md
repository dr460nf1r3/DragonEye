# Open issues

This is the list of known issues of the [follow-ups](README.md) that were not corrected before their branch was
merged. Remove an entry in the commit that corrects it.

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
- **Low** `feature:silences` `SilenceFormViewModel.kt`, `SilenceListViewModel.kt`: a write ends if the user closes the screen before
  the server answers. Whether each write is affected is not checked.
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
- **Low** `core:dashboard` `SnapshotFormat.kt`: an old snapshot of a panel with transformations appears without a notice.
- **Low** `core:chart`: the cells of the heatmap and the histogram offer no links, and the links of an XY point have no
  test of the screen.
- **Low** `core:chart` `PlotSpeedTest`: the limit is 2 seconds, and the test failed one time on a machine with a high load.

## Not verified

These items have no proof, because they need a device or a service that the test stack does not have:

- The app has not run on a real phone. The end-to-end test runs it in an emulator.
- The watch app has not run on a watch or in a watch emulator, and no item went through a real Data Layer. What Google
  Play services do with the items after the phone app is removed is not documented. See [the watch test](../src/watch-test.md).
- TalkBack, the haptics and the gestures are only tested as semantics on the JVM.
- The regular expressions for hidden signs, dashes and accents ran on the JVM. Android compiles them with ICU, which can
  read a class of characters in another way.
- A push through Firebase, and a login with another OIDC provider than Authelia.
- A release that is signed with the real keys, and the F-Droid repository on GitHub Pages.
- The baseline profile, which needs a recording on a device.
- About 180 reference images of the panel types changed in the last review rounds. Only a part of them was looked at in full
  size.
