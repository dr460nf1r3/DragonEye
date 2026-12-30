# Wear Widget for Wear OS 7

The alerts of the phone in a Wear Widget. The work has not started, because its libraries are not stable (section 1).

## 1. State of the platform on 2026-12-30

| Library                                         | Version       | Date       | Stable |
| ----------------------------------------------- | ------------- | ---------- | ------ |
| `androidx.glance.wear:wear`, `wear-core`        | 1.0.0-alpha25 | 2026-12-16 | None   |
| `androidx.compose.remote:remote-*`              | 1.0.0-alpha26 | 2026-12-16 | None   |
| `androidx.wear.compose.remote:remote-material3` | 1.0.0-alpha18 | 2026-12-16 | None   |

Sources: the release notes of [Glance Wear](https://developer.android.com/jetpack/androidx/releases/glance-wear),
[Remote Compose](https://developer.android.com/jetpack/androidx/releases/compose-remote) and
[Wear Remote Compose Material 3](https://developer.android.com/jetpack/androidx/releases/wear-compose-remote).

- None of them has had a beta version. The notes give no date for one. The API still changes: alpha24 announced the removal of
  `WearWidgetBrush`, and alpha25 changed `WearWidgetDocument`.
- The work starts when all three have a stable version. Until then, the app has the tile only.
- `compileSdk` 37.2 and `targetSdk` 37 of the project are high enough.

The [migration guide](https://developer.android.com/training/wearables/widgets/migration) says what each watch shows if an
app has a tile and a widget:

| Watch                                                          | Shown  |
| -------------------------------------------------------------- | ------ |
| Wear OS 6                                                      | Tile   |
| Wear OS 7 without partial-height widgets, e.g. the Pixel Watch | Tile   |
| Wear OS 7 with partial-height widgets, e.g. the Galaxy Watch   | Widget |

## 2. Decisions

| Topic        | Decision                                                       |
| ------------ | -------------------------------------------------------------- |
| Large widget | The worst alert, and the counts by severity below it           |
| Small widget | The counts by severity                                         |
| Actions      | None. A tap opens the watch app                                |
| Test         | The emulator with Wear OS 7. The test watch is a Pixel Watch 4 |
| Tile         | Stays, as a service of its own                                 |
| Profiles     | The alerts of all profiles, no choice of a profile             |
| Data         | The data items of the phone. Their format does not change      |

- The guide recommends two services for an app that has a tile. With one service, the Pixel Watch and Wear OS 6 would show the
  widget stretched to a tile, and the present tile would be lost.
- The guide names the Pixel Watch as a watch without partial-height widgets, so the test watch shows the tile. It can prove that
  the tile still works next to the widget. The look and the updates of the widget on a real watch stay unverified, and
  `open-issues.md` gets an entry for this. Before the work starts, check if the Pixel Watch supports widgets by then.
- A widget of one profile would hide a critical alert of another one. The tile and the complication have the same rule.

## 3. Content

| State                 | Large                                             | Small                          |
| --------------------- | ------------------------------------------------- | ------------------------------ |
| Alerts                | Mark, name, profile and age. Below it, the counts | The counts                     |
| Alerts, and a doubt   | The reason replaces profile and age               | A question mark at each number |
| Only old alerts       | _Old data_ and the time, no name, then the counts | The counts, grey, with a clock |
| App lock, or no names | The counts and the time of the data               | The counts                     |
| No alerts             | Green mark, _No active alerts_, time of the data  | Green mark, _No active alerts_ |
| An old zero           | _Old data_ and the time, no green mark            | _Old data_                     |
| No data               | The words of `WatchState.words`                   | The same, in one line          |

- `WatchOverview` and `WatchState.words` decide the content, as for the tile and the complication. The widget has no texts of its
  own for a state.
- With one profile, the large widget has the severity in place of the name of the profile.
- A count over 999 is "999+". If three severities with long numbers do not fit, the numbers get smaller, as on the tile.
- Marks, shapes and colours come from `core:look`. The container has the colour of a list row, and never black or no colour,
  because the system cuts it to the shape of the watch maker.
- `dynamicRemoteColorScheme` gives the fixed colours named `WearM3.*` in a widget in alpha18. Whether the system replaces them
  with the colours of the watch face needs a check on the emulator.

### Size

- The previews of the library have a container of 64 dp (small) and 124 dp (large) height with 10 dp padding. That leaves 44 dp
  and 104 dp. On a display of 204 dp, the content is about 163 dp wide.
- The watch maker sets the real size. The layout reads it from `WearWidgetParams`, fills the container and has no fixed width.
- The two parts of the large widget get at least 48 dp each, because each of them is a target for a finger.

## 4. Taps

- A tap on the worst alert opens this alert in the watch app. Each other tap opens the list.
- `WatchActivity` cannot open an alert from outside yet. It needs an intent with the profile and the fingerprint, which opens
  `WatchPlace.Alert` above the list.
- The activity is exported, so each app on the watch can send this intent. It accepts only a fingerprint and a profile that the
  watch has data for, only shows the alert, and never starts an action.
- The `PendingIntent` is immutable and needs its own data URI for each alert. Two intents that differ only in their extras
  are the same one for Android, and an old tap would open the wrong alert.

## 5. Updates and old data

- `WatchSurfaces.update` also calls `triggerUpdateAll` of the widget. The phone writes the same content at most every 10 minutes,
  so there is no further limit.
- `triggerUpdateAll` is a suspending function with a limit of 10 seconds, and `PhoneEventService` can end earlier. The call
  thus needs a scope that keeps the process alive until its end.
- A widget has **no timeline**. The tile and the complication change to _Old data_ by themselves, but the library has nothing of
  this kind in alpha25. A widget that stays as it is would show old counts as current ones, and this must not happen.
- The document of the widget thus has each frame of `Glance.timeline`, and selects one by the clock of the watch.
  `RemoteTimeVariables` has the year, the day and the minute of the day as public values. The seconds since 1970 are internal in
  alpha26. A comparison of the minute alone fails after midnight.
- The time of the data is always in the large widget, so a user can see its age also if the selection fails.
- Before the rest of the work, a test on the emulator must show that the system draws the widget again at that time. If it does not, the
  watch app plans one update for each time in `changesAfter`. This costs a start of the process, so it is the second choice.

## 6. In the code

- The widget is in `wear:tile`, next to the tile and the complication, because all three share `Glance`, `Timeline` and
  `StateWords`. The module then needs the Compose compiler. Its description in section 4.3 of the base specification changes.
- `AlertsWidgetService` has the action `androidx.glance.wear.action.BIND_WIDGET_PROVIDER` only, and not the one of the tile.
- `res/xml` has both containers and `group="org.dr460nf1r3.dragoneye.wear.tile.AlertsTileService"`. A watch that changes to
  widgets then replaces a tile that the user already has. The class name of the tile thus must not change any more, and a test
  compares it with the group.
- `preferredType` is `LARGE`, because the widget takes the place of a tile with the name of the worst alert.
- The detekt rule `UnsharedWearComponent` also refuses `androidx.wear.compose.remote.material3` outside the package of the widget.
- The marks are drawables of `core:look` as vectors, not bitmaps. The library refuses a document over 400 KB.
- `core:wear` and the phone do not change, so the version of the message format stays 2.

## 7. Tests

- The texts of each case in `WATCH_CASES`, for both sizes. `WatchStateTest` already fails for a state that is not in the table.
- The frame at a given time: before and after the end of the current data, after midnight, and with two profiles that become old
  at different times.
- Images of both sizes on a small and a large display, square and round container, in German, with the largest font, and with the
  operations of the oldest renderer (`useBaselineHostVersion`). `wear-testing` alpha25 has no classes yet, so the images need
  `WearWidgetPreview` under Robolectric. No run has proved this.
- A tap on the alert opens the alert of its own profile. An intent with an unknown profile opens the list.
- The preview images in the manifest are copies of reference images, as for the tile.
- On the emulator with Wear OS 7: both sizes, a tap, the change to _Old data_ after 30 minutes, and the change from the tile to the
  widget after an update. The emulator has no phone, so a debug build needs sample data.
- _Test on a real watch_ gets one step for a watch without widgets: the tile stays in its place after the update. The steps for the
  widget are there too, for a watch that shows it.

## 8. Documentation

The page _Watch_ gets a section on the widget with an image of each size, and says that a watch without widgets shows the tile.

## 9. Not included

- A widget for a dashboard panel. The phone sends no dashboards to the watch.
- A widget on Wear OS 6.
- A choice of the content by the user. The library supports a setup screen, so this can come later.
