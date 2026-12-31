# Offline state

Follow-up 6. Without a connection, the app shows the last data of the starred dashboards, the alerts, the silences and
the dashboard list, each with its age.

## 1. Decisions

- The app keeps the starred dashboards with their results, the last alert list, the last silences and the dashboard
  list.
- Each screen shows the age of its data.
- A write is refused without a connection, with a clear message. The app has no queue of writes.
- No log line is stored on the device.
- One module has the rule for the age of a value, for the screens, the widgets, the tile and the watch.
- The result of a request decides if the app is offline. The network state of Android only explains it and starts a new
  attempt.
- The storage is encrypted files with Tink, without a database (section 7).
- Kept data of another format version is deleted. The app has no migration of it, because the next connection gives new
  data.

## 2. Reference sources

- `grafana/grafana` 13.4.0 (AGPL-3.0): the status codes of `pkg/util/proxyutil/reverse_proxy.go` and
  `pkg/api/ds_query.go`, which section 5 uses. Nothing is ported.
- `grafana/grafana-prometheus-datasource` 13.3.2: the status of a failed query. Nothing is ported.
- OkHttp 5.5.1 (Apache-2.0): `EventListener`, and `SocketEffect` of MockWebServer for the tests.

## 3. What the device keeps

| Data                          | Written after                                  | Limit                        |
| ----------------------------- | ---------------------------------------------- | ---------------------------- |
| Starred dashboard and results | Each round of queries, at most once per minute | 16 MiB of JSON per dashboard |
| Alerts                        | Each answer, also from a push or from polling  | 16 MiB of JSON               |
| Silences                      | Each answer that a part of the app reads       | 16 MiB of JSON               |
| Dashboard list                | Each complete list, and each accepted star     | 16 MiB of JSON               |

- The app does not keep results of the query console, log lines, traces, targets, rules, stack health or the alert
  history. Without a connection, these screens show the value in memory with its age, or the error.
- The query log of section 6.3 of the base specification is not a part of the kept data, so the user can still read the
  old queries.
- A log line, a trace and its spans are content of the user. The rule `Panel.isConfidential` is an allow list, because
  a deny list would miss each new data source plugin. An error in the allow list only means that a panel has no kept
  data. The app keeps the result of a panel only if each of its queries is one of these:
  - A query of a data source of the type `prometheus`. `METRIC_SOURCES` in `ConfidentialContent.kt` is the only place
    for a further type.
  - A metric query of Loki without a part of a line, see [the logs panel](loki-logs.md#61-the-logs-panel).
  - A server expression. The server gets all queries of the panel for it, so the other queries decide.
- The panels `logs`, `logstable` and `traces`, an answer with log lines or spans, and a panel that shows the result of a
  confidential panel are confidential too.
- A confidential panel keeps its title and position. Its place shows _Only metrics are saved_. `SnapshotWriter`
  removes the result, so it never reaches the file. The fill and the refresh in the background do not query such a
  panel.
- If a variable of a dashboard has values from log lines, the kept dashboard is deleted and no new one is written. The
  values are in the titles too, so it is not sufficient to leave out panels.
- An alert list and a news panel have no kept rows. A dashboard list and an annotations list keep their rows
  ([Panel types](panel-types.md)). A kept annotation of a list has no author.
- The annotations and the alert states of a dashboard are kept as a part of it. Section 10 of
  [the annotations](annotations.md#10-snapshots) has the fields.
- The values of the widgets stay in the file of the widgets, because the home screen shows them without the app.

### Complete dashboards

- After the visible panels have an answer, the app queries the other panels of a starred dashboard one time, so the
  offline view has no gaps. It runs two of these queries at the same time, and a visible panel always goes first. This
  is the fill.
- The fill uses the variables and the time range of the open dashboard. It runs again when the user changes them, and
  at the earliest 15 minutes after the last fill with the same ones.
- The 15 minutes count for each panel. If the user leaves the dashboard early, the fill stops, and the next one
  continues with the panels that have no result. An outage ends a fill too.
- Whether a result is due follows the time since the start of the phone (`ElapsedTime`), because the user or the network
  can set the clock. A saved result only has the time of the clock, so a time in the future makes it due.
- The fill includes the panels in closed rows. It queries at most 100 panels, in the order of the dashboard.
- A part of a dashboard without a new answer keeps its earlier content and its earlier age. This is the one rule of
  `DashboardSnapshot.over`. A failure thus never gives a dashboard with fewer panels than before.
- An earlier result only counts if it answers the same question: the queries with all values filled in, the time range
  and the transformations (`questionOf`). A change of a variable that a panel does not use thus keeps its result, on the
  screen and in the kept dashboard. Without this rule, the values of one host would stand under the name of another.
- The rule also counts when the dashboard of the server takes the place of the kept one, and after each change of a
  variable or of the time range. `DashboardViewer.samePanels` names the panels that ask the same in both. They keep
  their answer on the screen, without the error of the last attempt.
- The annotations count only while the values of all variables are the same, because each query of an annotation can use
  each variable.
- After a change of the time range or of the variables, the app keeps the complete earlier dashboard until each panel
  has an answer. A panel blocks the change if it had no turn yet, or if its error is a problem of the server. A panel
  whose own query is wrong does not count, because it would never have an answer. Neither does a hidden panel after
  the first 100.
- While a variable still loads, nothing is written, because the panels that need it have no answer yet.
- A panel whose transformation the app does not have gives an error that ends its earlier value
  (`StackError.isEndOfEarlierValue`), because the old value can be wrong.
- The mark that a panel ignores a filter is a part of its kept result (`unfiltered`). Without it, the offline view would
  show data of all hosts under the name of one.
- Each panel has its own time and its own range. A panel that is more than 5 minutes older than the newest panel shows
  its own age.
- A dashboard is kept with the time range and the variables that the user chose last.
- When the panels need more than 16 MiB, the ones that do not fit are left out, in the order of the dashboard. They show
  _Too large to save_.
- `KeptWriter.retain` deletes the kept dashboards that are not in the last dashboard list. An entry that is newer than
  the list stays, because the user can have made and starred this dashboard after the answer of the server.

### Refresh in the background

- The refresh in the background is off by default. A star thus costs queries only while the dashboard is open.
- The profile has the setting _Refresh starred dashboards_ with an interval. The values are 15 minutes, 30 minutes,
  1 hour, 2 hours, 6 hours, 12 hours and 24 hours. 15 minutes is the minimum of WorkManager.
- The profile has two more switches for it: _Only on an unmetered network_ and _Only while charging_. Both are on by
  default.
- The setting is on the page of the profile and only while its user is signed in. If the data for offline use is off,
  it is disabled and says why.
- A run loads the alert list, the silences, the dashboard list and each starred dashboard of the profile, with the
  default time range and the variable values that the user changed. A value that the dashboard sets itself is not kept,
  because it can be another one tomorrow.
- A run uses the code of the fill with results of its own. An open screen thus never shows a value that a refresh
  changed.
- A run also reads the annotations and the alert states if the dashboard has a chart that shows them. It uses the switches
  of the dashboard and the width of a phone. If one of these queries fails, the kept events stay, and the run has no error
  because of it.
- A panel can have an error of the app itself, for example because the app does not have a transformation or cannot write
  the values of a variable into a query. A repetition gives the same error. A dashboard that only has such panels is thus
  complete: the run counts it, and the phone keeps its titles and texts. A wrong query of the dashboard is an error.
- A run starts with the dashboard whose data is the oldest. If its time is too short for all of them, each one still
  gets its turn. A dashboard that is not complete at the end keeps its old data.
- WorkManager runs it as one unique periodic work per profile, on the one `WorkManager` of the application. Android can
  delay a run, so the interval is a minimum and the settings page says so.
- A run does not start while the profile needs a login. It ends after the first answer that shows a problem of the
  server or of the login, so a server with a problem gets no more load. A refused or wrong query ends only its panel. A
  failed run gives no notification.
- A run has a limit of 2 minutes and of the storage limits of section 7. The settings show the time and the result of
  the last run.
- The work exists only while the switch and an interval are on, a dashboard has a star and the user is signed in.
  Another interval changes the existing work and does not start a second one.
- Each end of a session deletes the last run and the knowledge about the stars, because the next user can be another
  one. The interval and the two conditions stay until the profile is deleted.

## 4. Architecture

`core:model` has `Dated`, a value and the time when the app read it, `Reading`, the last `Dated` value and the problem
of the newest attempt, and `isFreshAt`, the one rule for the age of a value. The watch uses them too.

The JVM module `core:kept` has the storage contract of the last known value and the feed of a screen. It has no Hilt
and no Android, because the relay gets it through `core:alerts`.

| Type           | Content                                                                            |
| -------------- | ---------------------------------------------------------------------------------- |
| `KeptKind`     | A name, a format version and a serializer for one type of data.                    |
| `KeptStore`    | The storage contract: read, write, list the headers, delete one, a profile or all. |
| `KeptAttempt`  | One attempt: gives the kept value at once, then the answer of the server.          |
| `KeptFeed`     | Repeats the attempt after an interval, another network or another owner.           |
| `KeptWriter`   | Takes each answer and writes at most one time per minute for each entry.           |
| `OfflineStore` | The choices of the user for the kept data and the refresh, and the last run.       |

The module `offline` has the refresh in the background. The settings write the choices in `OfflineStore`, and `offline`
reads them.

### Way of a value

1. A screen collects a `KeptFeed`. It gets the kept value from the store immediately, with its age.
2. The feed reads from the server at the same time. The screen thus does not wait for a connection timeout.
3. A success replaces the value and clears the problem. A failure keeps the value and sets the problem.
4. The observers write. `ObservedAlertSource`, `ObservedDashboardCatalog` and `AnnouncedSilenceControl` give each
   answer to the `KeptWriter`, so a refresh after a push also updates what the user sees offline, and no screen writes
   an entry.
5. An observer only hands the value over. A slow or full storage thus does not delay the notification of an alert.

- `ProfileFeed`, `AlertFeed`, the feed of the silences and the dashboard list all use `KeptFeed`. `ProfileFeed` has no
  store. It is for data that is not kept, for example the targets, and follows the same rule in the memory of the
  process.
- An open dashboard uses only `KeptAttempt`. Its connection repeats the attempt, because the panels also have to load
  again. `DashboardViewer.open` gives a `Flow`, because the kept dashboard comes before the live one.
- While a new attempt runs, the problem of the last one stays on the screen, so the message does not flicker.
- The stack health has no retry after a change of the network, because each of its services has its own error.
- A screen reads the store one time and then lives from its own requests, so `KeptStore` has no function to observe an
  entry.
- The alerts and the silences of the alert list are one reading with one age. If only the silences fail, the alerts are
  current and the message says why the names of the silences are missing.
- `ProfileMemoryTest` finds each class that holds a value of a profile in a changeable property, also through other
  types. The class needs a line in the test that says why the next user gets nothing.

### Freshness

- A value is current when the newest attempt succeeded and the value is not older than 30 minutes. This limit is the
  same for all data.
- A value is stale in all other cases. A value from more than one minute in the future is stale, because the clock
  changed.
- A value that does not exist is missing, with its reason. The app never shows `0` or "no alerts" for it.
- `StackError.isOutage` of `core:model` decides for all parts of the app what an outage is.
- The time of a dashboard is outdated if the last query of each panel on the screen failed, also without an error of the
  whole stack. Grafana can answer while its data source does not. A panel that is not on the screen has no part in it,
  because the app does not refresh it.

## 5. When the app is offline

The result of a request decides, for these reasons:

- A server in the home network works on a Wi-Fi network without internet. Android does not call this network
  validated.
- With a VPN, Android reports a network although the server is not reachable, and the other way around.
- A server can stop while the phone has a perfect connection.

| Result of the request                        | Meaning             | Kept data                                 |
| -------------------------------------------- | ------------------- | ----------------------------------------- |
| No connection, timeout, status 502, 503, 504 | Outage              | Shown, with the offline banner            |
| Certificate not trusted, redirect to a login | No direct way       | Shown, with the error and its action      |
| Local network permission missing             | Permission          | Shown, with the button for the permission |
| Status 500 and others, answer not readable   | Server error        | Shown, with the error                     |
| Signed out                                   | Login needed        | Not shown, because the user is not known  |
| Status 403 or 404 for the data itself        | Not permitted, gone | Deleted, the error is on the screen       |

- The banner always names the real problem. Kept data thus does not hide an error that the user can correct.
- A status 403 or 404 deletes the entry at once, because the user has no right to it any more. For a panel, it deletes
  only the result of the panel, and for the annotations only these. The app remembers the refusal without a value
  until a success, so the next attempt does not show the old value again.
- A reverse proxy that answers with 404 while Grafana is down thus costs the kept entry. The next answer writes it
  again.
- When Grafana answers and only Prometheus does not, a panel query has the status 502 in its result. The panel then
  shows its kept result with a stale mark, if it answers the same question (section 3).
- When only Alertmanager does not answer, the proxy of Grafana gives 502 or 504. The alerts and the silences are then
  offline, and the dashboards stay live.
- _Signed out_ also removes the result of a panel and of the query console, so a chart does not stay under the message
  that asks for the login.

### Network state

The port `DeviceNetwork` of `core:model` gives the state of the default network: none, sign-in page, blocked or
connected. `core:device` implements it with `registerDefaultNetworkCallback` and declares the permission
`ACCESS_NETWORK_STATE`, which the APK also has through WorkManager. The app uses the state for three things only:

- The words of the banner after a failed request. _No network_, _Network needs a sign-in_ or _Network blocked for the
  app_ is more useful than _Server not reachable_. A certificate error in a network with a sign-in page gets the text
  of the sign-in page. The error is `StackError.NoNetwork` with its reason, so each screen and each notification gets
  these words without code of its own.
- A new attempt. When the default network changes and the last result of a visible screen was an outage, the screen
  reads again after one second. It does this one time per change.
- A write without any network, see section 6.

The state never stops a read and never marks data as current.

## 6. Writes

- These writes need the server: acknowledge, silence, extend and end a silence, undo, star, and the annotations.
  They are not stored for later and not repeated by the app.
- Without any default network, the app refuses the write immediately. In each other case it sends the write one time,
  because only the server knows if it is reachable. A network without internet can still reach a server in the same
  house.
- The buttons stay enabled on kept data. A disabled button gives no reason, and the connection can be back already.
- The message names the action and the reason, for example _Not acknowledged. No network. Nothing was changed. Your
  phone has no network connection._ It has the button _Try again_, which sends the same change, and a tap on it is a
  new decision of the user.
- A refused star has its own message next to the state of the list, so the user sees that the list itself is current.
- A refused undo does not say that nothing was changed, because an undo can have two writes.
- An undo that restores a silence reads the silences before it writes one. If a silence with the same content exists,
  for example from the first attempt, it uses this one.
- `RemoteControl` counts the alerts on the server before it saves a silence. An action on an old list thus never uses
  the old number of alerts for the confirmation.
- A form keeps its text after a refused write.
- The notification actions use the same rule and the same words. An answer that comes after the sign-out does not
  bring the notification back.
- An architecture test forbids `RemoteControl`, `SilenceControl` and `SilenceRestore` in a class with the suffix
  `Worker` and in a Hilt entry point, so nobody adds a queue of writes by accident.

### A write without an answer

A connection can end after the server has the request. _Nothing was changed_ would then be wrong.

- The error `StackError.AnswerLost` says that a write left the phone and has no answer. An `EventListener` of OkHttp
  records if the request was started. A status 502 or 504 for a write has the same meaning.
- The message is _No answer. The change may be saved or not. Check the current state before you repeat it._ It has no
  button _Try again_. The next successful read shows the truth.
- The body of each write is a `OneShotBody`, so OkHttp cannot send it a second time after a broken connection.
- `AnswerLost` never belongs to a read. A read without an answer is `Unreachable`.

A sign-out, a profile change and the settings work without a connection, because they change the phone. The
registration for push repeats in the background. It restores a state and is not an action of the user on the
stack.

## 7. Storage

- `EncryptedKeptStore` in `core:device` keeps one file per entry in `noBackupFilesDir/kept/<profile>/<owner>/`. The
  names of the profile, of the owner and of the file are digests, because a server gives the IDs and the login name.
- A file has two encrypted parts: a small header and the content. The header has the kind, the format version, the
  ID, the title, the time and the mark if the size limit can delete the entry. A list reads only the headers.
- The content is JSON, compressed with gzip and then encrypted with the AES-256-GCM key set of the app.
- The path is part of the encryption of the header, and the encrypted header is part of the encryption of the content.
  A file or a part of it is thus not valid in another place.
- A write replaces the file as a whole with `AtomicFile`. If the storage is full, the old file stays with its old age.
- A file that cannot be decrypted or has another version is deleted and counts as missing. A Keystore that does not
  answer for a moment is not a reason to delete.

### Format version

- Each `KeptKind` has a version number. A new optional field with a default value does not change it.
- Each other change increases the number, and the app then deletes the old entries. The next connection writes new
  ones.
- A test decodes a committed sample file of each kind. It fails when the format changes without a new number, and its
  message says so.
- The app deletes the directory `snapshots`, which versions before this format used, at each start.

### Limits

- All kept data of the phone has at most 64 MiB on the storage. When a write goes over this, the oldest dashboards are
  deleted first. The alerts, the silences and the dashboard list are never deleted for this reason.
- An entry over 16 MiB of JSON is not written, and its old entry stays with its old age. The log gets the kind and the
  size.
- An entry that is older than 30 days is deleted at the first access after the start of the app.

### Why no database

| Point      | Files with Tink         | Room with SQLCipher                      | Room with encrypted fields    |
| ---------- | ----------------------- | ---------------------------------------- | ----------------------------- |
| New parts  | None                    | Room, a KSP processor, a native library  | Room, a KSP processor         |
| APK        | No change               | 4.1 MB for all processor types           | Small                         |
| Encryption | One key set, exists     | A second key and its life in memory      | Titles and times stay visible |
| New format | Delete the entry        | A schema and a migration for each change | The same                      |
| Query      | By profile, kind and ID | SQL, which nothing here needs            | SQL, but not on the content   |

Each entry is read and written as a whole, so a database only adds cost. `androidx.security:security-crypto` is not
used, because Tink and DataStore already do its work.

## 8. User interface

No new hero element (base specification, section 5.1). The offline state stays quiet, and the severity of an alert
keeps its colour.

### Age

- `DataAge` in `core:ui` writes the age. It uses `TimeText`, and the text follows the clock each minute. The minute
  starts again when the user comes back and when the time or the time zone changes, because the wait stands still
  while the phone sleeps.
- The top bar of each screen with data has the age as its subtitle, for example _Updated 2 minutes ago_. A stale value
  has the clock icon and the short text _3 hours ago_, and the message below the bar has the full text _Saved 3 hours
  ago, 14:05_. A screen reader gets the full text from both. The bar stays visible when the banner scrolls away.
- The query console shows the age at its result, because its top bar has no data.
- The screens for the profile, the settings and the forms have no age, because their data is on the phone.
- A time in the future gives no relative age. The text is then the date and the time.

### Offline banner

- `KeptNotice` in `core:ui` is a `NoticeCard` with the warning colour roles, the words of section 5, the age and the
  button of `ErrorAction`.
- It is the first item of the content. It appears and goes away with the springs of `MaterialTheme.motionScheme`.
- While the first attempt runs, the kept content has only the age and the progress indicator. The banner comes with
  the failure. After the success, the content changes in place and the scroll position stays.
- A dashboard with kept results opens like a pull to refresh. The one indicator is at the top, until each panel on the
  screen with a kept result has a new answer or an error. Only a panel without a result has an indicator on its card.
- The kept dashboard stays on the screen until all variables of the new one have their values. Otherwise the panels
  that wait for a variable would be empty for a moment. Without a kept dashboard, a panel shows its result before the
  variables that it does not use are there.
- A scroll and the refresh interval do not show the indicator at the top.

### Screens

- **Dashboard list**: the complete list with folders and search. A starred dashboard with data shows its age. A
  dashboard without data shows _Not saved_, and a tap explains how a star keeps it. The button _Open anyway_ is there,
  because the connection can be back already.
- **Dashboard**: the kept panels. The time range, the variables and the refresh interval show their values and are
  disabled, with a text below them that says why. Zoom, cursor, legend and full screen work with the kept points. The
  time axis ends at the end of the kept range.
- **Alerts**: the kept alerts with filters, groups and detail. An alert shows when it started, and not how long it
  fires, because nobody knows if it still fires.
- **Empty lists**: an old empty list has the time, for example _No alerts at 14:05_, and the neutral mark. The green
  mark is only for a current list. `Emptiness` of `core:ui` has both texts of each empty list, and a new list does not
  compile without its text for an old answer.
- **Silences**: the state of a kept silence comes from its start, its end and the clock of the phone. A silence whose
  end has passed says _Ended at 15:00, if nobody changed it_. A current list has the states of the server, because the
  clock of the phone can be wrong.
- **Settings**: _Data for offline use_ has a switch, the size and the button _Delete saved data_. It is one switch for
  the whole app, because the size and the storage limit are also for all profiles. The switch is on by default. Off
  deletes the data and stops the writer.
- **Widgets and tile**: a status 502, 503 or 504 says _Server not reachable_.

### Shared content

The user can share kept data, because a chart or an alert is needed for a report during an outage too. The receiver does
not see the banner of the app, so the content says how old it is:

- An image has the line _Data from_ with the date, the time and the time zone of the answer. It is absolute, because
  _2 minutes ago_ is wrong as soon as somebody reads it later.
- The name of an image or a CSV file has the time of the data and not the time of the share. A CSV file has no line for
  the age, because a program would read it as a row.
- The text of an alert has the same line as the image.

Data that is not kept has these times too, so the receiver never needs to know in which state the app was. A confidential
answer is not kept, so it can only be shared while the app has it from the server.

### Accessibility

- Stale is never shown by colour only. It has the clock icon and a text.
- Kept content is not dimmed, because the contrast of 4.5:1 must hold.
- The reason in the banner is a polite live region. The age is outside of it, or a screen reader would speak each
  minute.
- A disabled control has its reason as a state description, because TalkBack users do not see the message above the
  panels. `TimeButton` takes the reason in place of a Boolean, so no caller can turn it off without one.
- A screen reader reads the age of a panel after its title.

## 9. Not included

- A queue of writes, also not as a setting.
- Kept data for dashboards without a star.
- Kept results of the query console, log lines, traces, targets, rules, health and history.
- An export of the kept data as a whole. What a screen shows of it can be shared, see section 8.
- Other time ranges or variables in the offline view. Only the last one is kept.

## 10. Tests and test stack

### Unit tests

- `KeptStoreContract` of `testing:fakes`, which `FakeKeptStore` and the real store both run: write, list, replace,
  delete, two profiles, another owner, another version.
- The freshness: the limit, the failed attempt, the clock that goes back.
- `KeptFeed`: the kept value comes before the answer, a failure keeps it, a change of the profile never shows the
  value of the other one.
- `KeptWriter` with virtual time: one write per minute, the last value wins, no write after a sign-out.
- The fill: visible panels first, two at the same time, no second fill before 15 minutes, no query without a star.
- `SnapshotWriter` removes the result of each confidential panel. The test looks for the text of a log line and the
  tag of a span in the encoded snapshot.
- Each row of the table in section 5.
- MockWebServer gives the failures with TLS: a refused connection, a connection that ends before and after the request
  (`SocketEffect.CloseSocket`), a server that stalls (`SocketEffect.Stall`), an unknown certificate, a redirect, 502,
  503, 504 and a page in place of JSON. For a write that loses its answer, the server counts exactly one request.

### Robolectric tests

- Refresh in the background: off by default, the work exists only while the setting is on and a star exists, each
  interval and both constraints reach WorkManager, a failed answer ends the run, a sign-out cancels the work, and the
  push, the surfaces and this work share one `WorkManager`.
- `EncryptedKeptStore`: restart, damaged file, moved file, parts of two files, full storage, eviction, 30 days, lost
  key, Keystore error. No title, UID, label or profile name is readable in the files or in their names.
- `DeviceNetwork`: each state, and one new attempt per change.
- `DeviceFilesTest` of `core:device`: sign-out, deletion of a profile and another Grafana URL leave no file in `kept`.
  Robolectric has no Keystore, so the test gives the store its own key. The tests of the app lock in `app` prove that a
  locked app shows no kept data, because it shows no screen.

### Test stack

- `CuttableConnection` of `testing:stack` is the HTTP client of one phone, which a test can cut. It fails at the look
  for the address and closes its connections, as a phone without a network does. A TCP forwarder would need another
  port, and the addresses of the login have the port of Caddy. The `stackTest` suites of `core:dashboard` and
  `core:alerts` sign in, read, cut the connection, start the app classes again and read the kept values with their
  age. They then try a star or a silence, connect again and see no change on the server. The other suites are not
  disturbed.
- `nix run .#stack-test` stops real processes as its last step, one after the other: Alertmanager, Prometheus and
  Grafana. It checks the status that the app gets for each one (section 5), starts the process again and waits until
  it is ready. It runs this step only when the script itself started the stack.
- `scripts/e2e.sh` turns on the airplane mode of the emulator, removes the way to the stack, starts the app again and
  finds the kept alerts with their age.

### Images

- Screen images: the banner for each network state, the dashboard list, a dashboard with a missing, an older and a
  logs panel, the alerts, the old empty list, the silences, the settings, a refused write. Light, dark, wide and with
  a large font.

## 11. Security

Kept data has host names, label values, comments and names of users. It gets the protection of the logins.

- The files are encrypted with a key set that a key of the Android Keystore protects. They are in the directory
  without backup, `android:allowBackup` stays `false`, and `data_extraction_rules.xml` stays closed.
- An entry belongs to an owner, which is a digest of the Grafana URL and the login name. The store gives a value only to
  the same owner. Another Grafana or another user of the same profile thus never sees the data of the one before. The
  alerts and the silences also have the UID of their data source.
- The value of an answer in memory belongs to the profile, the URL and the user (`ProfileOwners`). Another
  owner gets nothing of it. This is also true without a sign-out in between.
- The store takes the whole profile of the request. If the profile has another address by then, the store refuses the
  value, so an answer of the Grafana before never gets into a file.
- An answer to a read that comes after the end of its session is `SignedOut`, because it belongs to nobody. An error is
  `SignedOut` too if another user has signed in, because the app deletes data after a refusal. The answer of a write is
  always given, because the server made the change.
- A sign-out, the deletion of the profile, another Grafana URL and another login method delete the kept data of the
  profile. The deletion comes after the change and is repeated if it fails. Section 4.7 of the base specification has
  the steps and all stores.
- If a session ends by itself, the data stays, but no screen shows it before a new login of the same user. A login of
  another user deletes it.
- A new password or token of the same user keeps the data.
- A locked app reads no kept data for a screen. The refresh after a push still writes, so the key set is
  not bound to an unlock. The protection against a stolen unlocked phone is the lock screen of the app, not the
  encryption.
- While _Data for offline use_ is off, no entry has an owner, so the store reads and writes nothing. The deletion
  follows, and the user cannot stop it by leaving the screen. If the process ends before it, the next start of the app
  deletes the data. If the choice cannot be saved, the data stays.
- If the file with the choices is damaged, the switch and each refresh are off. A user who turned the data off must
  not get it back without a choice.
- If the master key cannot decrypt the key set, the files are deleted and the user signs in again. If the Keystore says
  that it does not know the master key, the app gives an error and makes no new key set, because the same answer is
  possible during a fault and a new key set makes all encrypted files useless. If the key is really gone, the user
  deletes the encrypted data on the page of the profile. The next access then deletes each kept entry, because the new
  key cannot decrypt it (section 4.7 of the base specification).
- The log has the kind, the size and the type of an error. It never has a title, a label, a value or an address.
- The app cannot overwrite deleted flash memory. The key set stays, because the other profiles need it.
