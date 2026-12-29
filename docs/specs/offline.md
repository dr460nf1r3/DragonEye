# Offline state

Follow-up 6. Without a connection, the app shows the last data of the starred dashboards, the alerts, the silences and
the dashboard list, each with its age.

## 1. Decisions

- Kept data: The starred dashboards with their results, the last alert list, the last silences and the dashboard list.
- Age: Each screen shows the age of its data.
- Writes: Refused without a connection, with a clear message. The app has no queue of writes.
- Logs: No log line is stored on the device (follow-up 1).
- Rule: One freshness rule in one module, for the screens, the widgets, the tile and the watch.
- Offline: The result of a request decides. The network state of Android only explains it and starts a new attempt.
- Storage: Encrypted files with Tink, as today. No database.
- Base specification: This follow-up replaces the offline snapshot of its section 6.1. Its sections 4.3, 5.3 and 10
  change with the code.
- Format change: Kept data of another format version is deleted. The app has no migration of it.

## 2. Reference sources

- Android guide "Build an offline-first app" (read 2026-12-27): The local value first, and writes only when online.
- `android/nowinandroid`, branch `main` (Apache-2.0): To read. Its network monitor decides the offline state alone,
  which section 5 does not do.
- `grafana/grafana` 13.4.0 (AGPL-3.0): The status codes of `pkg/util/proxyutil/reverse_proxy.go` and
  `pkg/api/ds_query.go`. To read, nothing is ported.
- `grafana/grafana-prometheus-datasource` 13.3.2: The status of a failed query. To read, nothing is ported.
- OkHttp 5.5.1 (Apache-2.0): `EventListener`, and `SocketEffect` of MockWebServer for the tests. It is a dependency
  today.

## 3. What the device keeps

| Data                          | Written after                                  | Limit                        |
| ----------------------------- | ---------------------------------------------- | ---------------------------- |
| Starred dashboard and results | Each round of queries, at most once per minute | 16 MiB of JSON per dashboard |
| Alerts                        | Each answer, also from a push or from polling  | 16 MiB of JSON               |
| Silences                      | Each answer that a part of the app reads       | 16 MiB of JSON               |
| Dashboard list                | Each complete list, and each accepted star     | 16 MiB of JSON               |

- The app does not keep results of the query console, log lines, traces, targets, rules, stack health or the alert history.
  Without a connection, these screens show the value in memory with its age, or the error.
- The query log of section 6.3 stays as it is, so the user can still read the old queries.
- A log line, a trace and its spans are content of the user. The rule `Panel.isConfidential` is an allow list, so a data
  source that the app does not know is confidential. The app keeps the result of a panel only if each of its queries is
  one of these:
  - A query of a data source of the type `prometheus`.
  - A metric query of Loki without a part of a line, see [the logs panel](loki-logs.md#61-the-logs-panel).
  - A server expression. The server gets all queries of the panel for it, so the other queries decide.
- A confidential panel keeps its title and position. Its place shows "Only metrics are saved". `SnapshotWriter` removes the
  result, so it never reaches the file.
- An alert list and a news panel have no kept rows. A dashboard list keeps its rows ([Panel types](panel-types.md)).
- The annotations of follow-up 3 are kept as a part of the dashboard, and so are its alert states. Section 10 of
  [the annotations](annotations.md#10-snapshots) has the fields.
- The values of the widgets stay in the file of the widgets, because the home screen shows them without the app.

### Complete dashboards

Today a snapshot has only the panels that were on the screen in the last 5 minutes. This changes:

- After the visible panels have an answer, the app queries the other panels of a starred dashboard one time. It runs
  two of these queries at the same time, and a visible panel always goes first. This is the fill.
- The fill uses the variables and the time range of the open dashboard. It runs again when the user changes them, and
  at the earliest 15 minutes after the last fill with the same ones.
- It includes the panels in closed rows and leaves out the confidential panels. It stops when the user leaves the
  dashboard.
- It queries at most 100 panels, in the order of the dashboard.
- A part of a dashboard without a new answer keeps its earlier content and its earlier age. This is the one rule of
  `DashboardSnapshot.over`, and it applies to each part that a dashboard has, also to the annotations. A failure thus
  never gives a dashboard with fewer panels than before.
- The earlier result of a panel has another time range or other variables after a change of the user. The app then
  keeps the complete earlier dashboard until each panel has an answer. A panel whose own query is wrong does not
  count, because it would never have one.
- Each panel has its own time and its own range. A panel that is more than 5 minutes older than the newest panel shows
  its own age.
- A dashboard is kept with the time range and the variables that the user chose last. The saved data gets a field for
  the time range, because today the offline view shows the default range of the dashboard above other data.
- When the panels need more than 16 MiB, the writer leaves out the ones that do not fit. They show "Too large to
  save".

### Refresh in the background

- The refresh in the background is off by default. A star thus costs queries only while the dashboard is open.
- The profile has the setting "Refresh starred dashboards in the background" with an interval. The values are
  15 minutes, 30 minutes, 1 hour, 2 hours, 6 hours, 12 hours and 24 hours. 15 minutes is the minimum of WorkManager.
- The profile has two more switches for it: "Only on an unmetered network" and "Only while charging". Both are on by
  default.
- A run loads the alert list, the silences, the dashboard list and each starred dashboard of the profile, with the
  default time range and the variable values that the user changed. It uses the code of the fill.
- WorkManager runs it as one unique periodic work per profile, on the one `WorkManager` of the application. Android can
  delay a run, so the interval is a minimum and the settings page says so.
- A run does not start while the profile needs a login. It ends after the first answer that shows a problem of the
  server or of the login, so a server with a problem gets no more load. A refused or wrong query ends only its panel. It gives no notification.
- A run has a limit of 2 minutes and of the storage limits of section 7. The settings show the time and the result of
  the last run.
- A sign-out, the removal of the profile or the last star cancels the work.

## 4. Architecture

`core:model` has `Dated`, a value and the time when the app read it, `Reading`, the last `Dated` value and the problem of
the newest attempt, and `Freshness`, the one rule for current, stale and missing. The watch uses them too.

A new JVM module `core:kept` has the storage contract of the last known value and the feed of a screen.

| Type           | Content                                                                             |
| -------------- | ----------------------------------------------------------------------------------- |
| `KeptKind`     | A name, a format version and a serializer for one type of data.                     |
| `KeptStore`    | The storage contract: read, write, list the headers, delete one, a profile or all.  |
| `KeptFeed`     | Gives the kept value at once, then the answer of the server, for the current owner. |
| `KeptWriter`   | Takes each answer and writes at most one time per minute for each entry.            |
| `OfflineStore` | The choices of the user for the kept data and the refresh, and the last run         |

### Way of a value

1. A screen collects a `KeptFeed`. It gets the kept value from the store immediately, with its age.
2. The feed reads from the server at the same time. The screen thus does not wait for a connection timeout.
3. A success replaces the value and clears the problem. A failure keeps the value and sets the problem.
4. The observers write. `ObservedAlertSource`, `ObservedDashboardCatalog` and a new observer of the silences give each
   answer to the `KeptWriter`, so a refresh after a push also updates what the user sees offline.
5. An observer only hands the value over. A slow or full storage thus does not delay the notification of an alert.

`ProfileFeed`, `AlertFeed`, the feed of the silences and the loader of the dashboards each have an own rule for the
last value today. They all use `KeptFeed` after this follow-up. `ProfileFeed` can have no store, for data that is not
kept.

`SnapshotStore`, `SnapshotFormat` and `KeptDashboards` are removed. `DashboardSnapshot` becomes the value of a
`KeptKind`. `DashboardViewer.open` gives a `Flow`, because the kept dashboard comes before the live one.

### Freshness

- A value is current when the newest attempt succeeded and the value is not older than 30 minutes.
- A value is stale in all other cases. A value from more than one minute in the future is stale, because the clock
  changed.
- A value that does not exist is missing, with its reason. The app never shows `0` or "no alerts" for it.
- `StackError.isOutage` moves to `core:model`. Today the dashboards read status 502 as an outage and the widgets read
  it as another error. Both use the same function after this follow-up.
- The watch app (follow-up 2) uses `Freshness` from `core:model` for its stale mark.

### Module graph

New and changed lines of section 4.3 of the base specification. A line with "adds" keeps its other modules.

```
core:kept          ──▶ core:model
core:alerts        ──▶ core:kept, core:model
core:dashboard     ──▶ core:kept, core:model
core:ui            adds core:kept
core:device        adds core:kept
app                adds core:kept
feature:dashboards, feature:alerts, feature:silences, feature:settings  add core:kept
```

`core:kept` has no Hilt and no Android, because the relay gets it through `core:alerts`. `testing:fakes` gets
`FakeKeptStore` and the contract test `KeptStoreContract`. The fake and the real store both run it.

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
  only the result of the panel. The app remembers the refusal without a value until a success, so the next attempt
  does not show the old value again.
- A reverse proxy that answers with 404 while Grafana is down thus costs the kept entry. The next answer writes it
  again.
- When Grafana answers and only Prometheus does not, a panel query has the status 502 in its result. The panel then
  shows its kept result with a stale mark, if the variables and the time range are the same.
- When only Alertmanager does not answer, the proxy of Grafana gives 502 or 504. The alerts and the silences are then
  offline, and the dashboards stay live.

### Network state

The port `DeviceNetwork` of `core:model` gives the state of the default network: none, sign-in page, blocked or
connected. `core:device` implements it with `registerDefaultNetworkCallback` and declares the permission
`ACCESS_NETWORK_STATE`, which the APK already has through WorkManager. The app uses the state for three things only:

- The words of the banner after a failed request. "Your phone has no network", "The Wi-Fi network needs a sign-in" or
  "Android blocks the network for this app" is more useful than "Server not reachable". A certificate error in a
  network with a sign-in page gets the text of the sign-in page.
- A new attempt. When the default network changes and the last result of a visible screen was an outage, the screen
  reads again after one second. It does this one time per change.
- A write without any network, see section 6.

The state never stops a read and never marks data as current.

## 6. Writes

- These writes need the server: acknowledge, silence, extend and end a silence, undo, star, and the annotations of
  follow-up 3. They are not stored for later and not repeated by the app.
- Without any default network, the app refuses the write immediately. In each other case it sends the write one time,
  because only the server knows if it is reachable.
- The buttons stay enabled on kept data. A disabled button gives no reason, and the connection can be back already.
- The message names the action and the reason, for example "Not acknowledged. Your phone has no network. Nothing was
  changed." It has the button "Try again", and a tap on it is a new decision of the user.
- `RemoteControl` counts the alerts on the server before it saves a silence. An action on an old list thus never uses
  the old number of alerts for the confirmation.
- A form keeps its text after a refused write.
- The notification actions use the same rule and the same words.

### A write without an answer

A connection can end after the server has the request. "Nothing was changed" would then be wrong.

- A new error `StackError.AnswerLost` says that a write left the phone and has no answer. An `EventListener` of OkHttp
  records if the request was started. A status 502 or 504 for a write has the same meaning.
- The message is "No answer. Check the silences before you repeat this." The next successful read shows the truth.
- The body of each write is a `OneShotBody`, so OkHttp cannot send it a second time after a broken connection.
- `AnswerLost` never belongs to a read. A read without an answer is `Unreachable`.

A sign-out, a profile change and the settings work without a connection, because they change the phone. The
registration for push repeats in the background as before. It restores a state and is not an action of the user on the
stack.

## 7. Storage

- `EncryptedKeptStore` in `core:device` replaces `EncryptedSnapshotStore`. It keeps one file per entry in
  `noBackupFilesDir/kept/<profile>/`. The names of the profile and of the file are digests.
- A file has two encrypted parts: a small header and the content. The header has the kind, the format version, the
  owner, the ID, the title and the time. A list reads only the headers. Today it decrypts each complete snapshot.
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
- The directory `snapshots` of the earlier versions is deleted one time, without a conversion.

### Limits

- All kept data of the phone has at most 64 MiB on the storage. When a write goes over this, the oldest dashboards are
  deleted first. The alerts, the silences and the dashboard list are never deleted for this reason.
- An entry over 16 MiB of JSON is not written, and its old entry stays with its old age. The log gets the kind and the
  size.
- An entry that is older than 30 days is deleted at the start of the app.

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

- `DataAge` in `core:ui` writes the age. It uses `TimeText`, and the text follows the clock each minute.
- The top bar of each screen with data has the age as its subtitle, for example "Updated 2 minutes ago". A stale value
  has the clock icon and "Saved 3 hours ago, 14:05". The bar stays visible when the banner scrolls away.
- The query console shows the age at its result, because its top bar has no data.
- The screens for the profile, the settings and the forms have no age, because their data is on the phone.
- A time in the future gives no relative age. The text is then the date and the time.

### Offline banner

- `KeptNotice` in `core:ui` is a `NoticeCard` with the warning colour roles, the words of section 5, the age and the
  button of `ErrorAction`. It replaces `SnapshotNotice`, `StaleMessage` and the error card of the offline list.
- It is the first item of the content. It appears and goes away with the springs of `MaterialTheme.motionScheme`.
- While the first attempt runs, the kept content has only the age and the progress indicator. The banner comes with
  the failure. After the success, the content changes in place and the scroll position stays.

### Screens

- **Dashboard list**: the complete list with folders and search. A starred dashboard with data shows its age. A
  dashboard without data shows "Not saved on this phone", and a tap explains how a star keeps it.
- **Dashboard**: the kept panels. The time range, the variables and the refresh interval show their values and are
  disabled, with a text below them that says why. Zoom, cursor, legend and full screen work with the kept points. The
  time axis ends at the end of the kept range.
- **Alerts**: the kept alerts with filters, groups and detail. An alert shows when it started, and not how long it
  fires, because nobody knows if it still fires.
- **Empty alerts**: an old empty list shows "No alert at 14:05" with the neutral mark. The green mark is only for a
  current list.
- **Silences**: the state of a kept silence comes from its start, its end and the clock of the phone. A silence whose
  end has passed says "Ended at 15:00, if nobody changed it".
- **Settings**: "Data for offline use" has a switch, the size and the button "Delete saved data". The switch is on by
  default. Off deletes the data and stops the writer.
- **Widgets and tile**: no visible change, except that status 502, 503 and 504 now says "Server not reachable".

### Accessibility

- Stale is never shown by colour only. It has the clock icon and a text.
- Kept content is not dimmed, because the contrast of 4.5:1 must hold.
- The reason in the banner is a polite live region. The age is outside of it, or a screen reader would speak each
  minute.
- A disabled control has its reason as a state description. A screen reader reads the age of a panel after its title.

## 9. Not in this follow-up

- A queue of writes, also not as a setting.
- Kept data for dashboards without a star.
- Kept results of the query console, log lines, traces, targets, rules, health and history.
- An export or a share of kept data.
- Other time ranges or variables in the offline view. Only the last one is kept.

## 10. Tests and test stack

### Unit tests

- `KeptStoreContract`: write, observe, list, replace, delete, two profiles, another owner, another version.
- `Freshness`: the limit, the failed attempt, the clock that goes back. The tests of `SurfaceContent` move with the
  rule.
- `KeptFeed`: the kept value comes before the answer, a failure keeps it, a change of the profile never shows the
  value of the other one.
- `KeptWriter` with virtual time: one write per minute, the last value wins, no write after a sign-out.
- The fill: visible panels first, two at the same time, no second fill before 15 minutes, no query without a star.
- `SnapshotWriter` removes the result of each confidential panel. The test looks for the text of a log line and the tag of
  a span in the encoded snapshot.
- Each row of the table in section 5, as one list of cases for all screens.
- MockWebServer gives the failures with TLS: a refused connection, a connection that ends before and after the request
  (`SocketEffect.CloseSocket`), a server that stalls (`SocketEffect.Stall`), an unknown certificate, a redirect, 502,
  503, 504 and a page in place of JSON. For a write that loses its answer, the server counts exactly one request.

### Robolectric tests

- Refresh in the background: off by default, the work exists only while the setting is on and a star exists, each
  interval and both constraints reach WorkManager, a failed answer ends the run, a sign-out cancels the work, and the
  push, the surfaces and this work share one `WorkManager`.
- `EncryptedKeptStore`: restart, damaged file, moved file, parts of two files, full storage, eviction, 30 days, lost
  key, Keystore error. No title, UID, label or profile name is readable in the files or in their names.
- `DeviceNetwork` with `ShadowConnectivityManager`: each state, and one new attempt per change.
- `DeviceFilesTest` of `core:device`: sign-out, deletion of a profile and another Grafana URL leave no file in `kept`.
  Robolectric has no Keystore, so the test gives the store its own key. The tests of the app lock in `app` prove that a
  locked app shows no kept data, because it shows no screen.

### Test stack

- `CuttableConnection` of `testing:stack` is the HTTP client of one phone, which a test can cut. The `stackTest` suites
  of `core:dashboard` and `core:alerts` sign in, read, cut the connection, start the app classes again and read the
  kept values with their age. They then try a star or a silence, connect again and see no change on the server. The
  other suites are not disturbed.
- `nix run .#stack-test` stops real processes as its last step, one after the other: Alertmanager, Prometheus and
  Grafana. It checks the status that the app gets for each one (section 5), starts the process again and waits until
  it is ready. This step needs `process-compose process stop`. It runs only when the script itself started the stack.
- `scripts/e2e.sh` turns the network of the emulator off, starts the app again and finds the kept alerts with their
  age.

### Images and documentation

- Screen images: the banner for each network state, the dashboard list, a dashboard with a missing, an older and a
  logs panel, the alerts, the old empty list, the silences, the settings, a refused write. Light, dark, wide and with
  a large font.
- An architecture test forbids `RemoteControl` and `SilenceControl` in a class with the suffix `Worker`, so nobody
  adds a queue of writes by accident.
- User documentation: a new page "Without a connection". The pages of the dashboards, the alerts, the silences and the
  security link to it.

## 11. Security

Kept data has host names, label values, comments and names of users. It gets the protection of the logins.

- The files are encrypted with a key set that a key of the Android Keystore protects. They are in the directory
  without backup, `android:allowBackup` stays `false`, and `data_extraction_rules.xml` stays closed.
- **Owner**: the header has a digest of the Grafana URL and the login name. The store gives a value only to the same
  owner. Another Grafana or another user of the same profile thus never sees the data of the one before. The alerts
  and the silences also have the UID of their data source.
- **Sign-out**: deletes the kept data of the profile first, then the login. It also removes the values of its widgets.
- **Memory**: the value of an answer in memory belongs to the profile, the URL and the user (`ProfileOwners`). Another
  owner gets nothing of it. This is also true without a sign-out in between.
- **Session ends by itself**: the data stays, but no screen shows it before a new login. A login of another user
  deletes it.
- **Removed profile, other Grafana URL, other login method**: the kept data is deleted before the profile changes.
- **New password or token of the same user**: the data stays.
- **App lock**: a locked app reads no kept data for a screen. The refresh after a push still writes, so the key set is
  not bound to an unlock. The protection against a stolen unlocked phone is the lock screen of the app, not the
  encryption.
- **Lost key**: the files are deleted, and the user signs in again as before.
- The log has the kind, the size and the type of an error. It never has a title, a label, a value or an address.
- The app cannot overwrite deleted flash memory. The key set stays, because the other profiles need it.

## 12. Done

The rules "Done means" of `AGENTS.md` apply. Also:

- A start in airplane mode shows the kept alerts within one second on a phone, without a wait for a timeout.
- A test on a phone covers airplane mode, a Wi-Fi network without internet, a VPN that is off and a sign-in page.
- No other module has an own rule for the age of a value. A search for the limit of 30 minutes finds one place.

## 13. Open

- Whether Android sends the sign-in page state in time for the first failed request. If not, the words change when it
  comes.
- The size of a kept dashboard of the owner. The limits come from synthetic data, not from a real stack.

## 14. Decisions that the owner can change

1. Files with Tink and no database (section 7).
2. No migration of kept data. A new format deletes the old entries (section 7).
3. The fill queries the hidden panels of a starred dashboard one time per opening (section 3). Alternative: only
   visible panels, which gives fewer queries and an offline view with gaps.
4. The refresh in the background is off by default, with an interval that the user sets (section 3). This is a decision
   of the owner.
5. One limit of 30 minutes for all data (section 4).
6. Kept data is shown for each error except signed out, 403 and 404 (section 5). Before, only an outage showed it.
7. The write buttons stay enabled offline (section 6). Alternative: disabled buttons with a text.
8. A sign-out deletes the kept data, and an expired session only hides it (section 11).
9. The refresh writes kept alerts also while the app lock is on (section 11). Alternative: no kept alerts with the app
   lock.
10. The limits: 16 MiB per entry, 64 MiB in total, 30 days (section 7).
11. The switch "Data for offline use" is on by default (section 8).

## 15. Decisions of the implementation

1. The contract for the stores of a profile is `ProfileData` in `core:model` (base specification, section 4.7). It has four ends in place of one, so each store decides in a `when` that the compiler checks.
2. Another Grafana URL deletes the query log too. The saved queries have the names of metrics and hosts of the old server.
3. The query log has a digest of its owner. A log without an owner follows decision 68.
4. After a session that ended by itself, the alerts that the user saw count as not seen, so they come back after the next login. The message that asks for the login stays, because it has no text of an alert.
5. An undo of a silence reads the silences before it writes one. If a silence with the same content exists, for example from the first attempt, it uses this one.
6. `ProfileOwners` is a port of `core:model`. `core:device` gives the owner from the saved profile and the login, for the kept data and for the query log. The store takes the whole profile of the request. If the profile has another address now, the store refuses the value, so an answer of the Grafana before never gets into a file.
7. An answer to a read that comes after the end of its session is `SignedOut`, because it belongs to nobody. If another user has signed in, an error is `SignedOut` too, because the app deletes data after a refusal. The answer of a write is always given, because the server made the change.
8. `KeptStore` has no function to observe an entry. A screen reads the store one time and then lives from its own requests, so nothing would use it.
9. The network state is in a new error `StackError.NoNetwork`. An error with its reason goes the same way as each other error, so each screen and each notification gets the right words without code of its own.
10. `NoNetwork` counts as an outage in the same way as `Unreachable`. Only the state "no network" refuses a write before it is sent. A network without internet access can still reach a server in the same house.
11. `KeptKind` leaves out the panels that do not fit into an entry, at each write. The rule for log lines is not here, because it needs the queries as the server got them. `SnapshotWriter` is the only class that makes a snapshot, and it applies `Panel.isConfidential`, which the widgets also use.
12. `KeptAttempt` is one attempt with the value before it, and `KeptFeed` repeats it after a change of the network. An open dashboard uses only `KeptAttempt`. Its connection repeats the attempt, because the panels also have to load again.
13. The 15 minutes of the fill count for each panel. If the user leaves the dashboard early, the next fill continues with the panels that have no result. An outage ends a fill.
14. A tap on a dashboard that is not saved explains how a star keeps it. "Open anyway" is there, because the connection can be back already.
15. A top bar shows the short age ("3 hours ago" with the clock icon), and the message below it has the full text with the time. A screen reader gets the full text from both.
16. A refused star has its own message next to the state of the list, so the user sees that the list itself is current.
17. Entries older than 30 days are deleted at the first access after the start of the app. The header of an entry says if the size limit can delete it.
18. While a new attempt runs, the problem of the last one stays on the screen, so the message does not flicker.
19. `AnnouncedSilenceControl` gives each list of silences that it reads to its `SilenceObserver`s. The alert screens and the silences thus keep the same entry, and no screen writes it.
20. The alerts and the silences of the alert list are one reading with one age. If only the silences fail, the alerts are current and the message says why the names of the silences are missing.
21. A kept silence has its state from its start, its end and the clock of the phone, calculated each minute. If it ended after the last answer, its card says "if nobody changed it". A current list has the states of the server, because the clock of the phone can be wrong.
22. The message of a refused change of a silence has the button "Try again", which sends the same change. After a lost answer there is no such button. A refused undo does not say that nothing was changed, because an undo can have two writes.
23. All ages come from one clock, `DeviceClock.source`. A test sets it with `WithClock`.
24. A list that is not kept, for example the targets, follows the same rule in the memory of the process. A refusal hides it, and another network of the phone loads it again after an outage. The stack health has no such retry, because each of its services has its own error.
25. The top bar of the stack health has the age, so the line "Read at" of the summary is removed.
26. The refresh in the background is the module `offline`. The choices of the user and the last run are in `OfflineStore` of `core:kept`, because the settings write them and `offline` reads them.
27. A refresh uses `PanelFill` with results of its own. An open screen thus never shows a value that a refresh changed, and the refresh does not wait 15 minutes after a fill.
28. A run starts with the dashboard whose data is the oldest. If 2 minutes are too short for all of them, each one still gets its turn. A dashboard that is not complete at the end keeps its old data, and a panel with an error keeps its old result with its own age and range.
29. The refresh keeps only the variable values that the user changed. A value that the dashboard sets itself can be another one tomorrow.
30. The profile stores if one of its dashboards has a star, from the last complete list. The work of a profile exists only while the switch and an interval are on, a dashboard has a star and the user is signed in. Another interval changes the existing work and does not start a second one.
31. Each end of a session deletes the last run and the knowledge about the stars, because the next user can be another one. The interval and the two conditions stay until the profile is deleted.
32. "Data for offline use" is one switch for the whole app, because the size and the storage limit are also for all profiles. While it is off, no entry has an owner, so the store reads and writes nothing. The deletion follows, and the user cannot stop it by leaving the screen. If the process ends before it, the next start of the app deletes the data. If the choice cannot be saved, the data stays.
33. If the file with the choices is damaged, the switch and each refresh are off. A user who turned the data off must not get it back without a choice.
34. The setting of the refresh is on the page of the profile and only while its user is signed in. If the data for offline use is off, it is disabled and says why.
35. `CuttableConnection` fails at the look for the address and closes its connections, as a phone without a network does. A TCP forwarder would need another port, and the addresses of the login have the port of Caddy.
36. `OfflineStore` and `NotificationStore` have the same contract `ProfileStates` of `core:model` for the value of a profile.
37. A saved result shows on a dashboard with a connection only if the variables have the same values. Without this rule, the values of one host stood under the name of another until the server answered.
38. The refresh and the fill do not query a confidential panel, because the phone could not keep the answer.
39. `ActionRunner` shows the result of a notification action through `ShownNotifications`, as the refresh does. An answer that comes after the sign-out therefore does not bring the notification back.
40. A `ProfileStates` store refuses a change for a profile that does not exist. The rule of the notification state is thus also the rule of the choices for the refresh.
41. `KeptFeed` starts again for another owner of the profile, and `KeptAttempt` has its memory per owner. A feature thus needs no rule of its own for a login. `FeedConditions` has the network, the owners and the clock, because each feed needs all three.
42. `ProfileMemoryTest` finds each class that holds a value of a profile in a changeable property, also through other types. The class needs a line in the test that says why the next user gets nothing. For a view model see decision 55.
43. For another time range or other variables, a panel without an answer blocks the change if it had no turn yet or if its error is a problem of the server. A user who leaves early thus keeps the complete dashboard of before.
44. The first 100 panels of a dashboard and the visible ones count for this rule. A panel that the app never asks for cannot block it.
45. Whether a result is due follows the time since the start of the phone (`ElapsedTime`), because the user or the network can set the clock. The clock only gives the age on the screen. A saved result has no other time than that of the clock, so a time in the future makes it due.
46. The age on the screen starts its minute again when the user comes back and when the time or the time zone changes, because the wait of a minute stands still while the phone sleeps.
47. `ProfileDataContract` is one test for all stores with data of a profile. `OfflineStore.note` saves the last run and the stars for the owner who had them at the start, and `KeptWriter` writes what waits only for the owner of the answer.
48. `FileNotificationStore` accepts a change without a session, because the user can change the rules of a profile that is signed out. `ShownNotifications` refuses the alerts of a user who is gone.
49. A control of the dashboard that is off while saved data is shown gives the reason as its state description, because TalkBack users do not see the message above the panels. `TimeButton` takes the reason in place of a Boolean, so no caller can turn it off without one.
50. The end of a session, of a profile or of an address does not depend on a store. `PendingEnds` notes the end first, and the app repeats a failed deletion at each start and each minute (base specification, section 4.7).
51. The note has the profile ID and not the owner. While it exists, the profile shows no saved data to anybody, also not to the same user after a new login. A store that failed one time can have data of any earlier user, and the note must not have a name.
52. The deletion runs one time, after the change. Before, it ran also in front of the change, and a failure there kept the user signed in.
53. `Sessions.signOut` and the changes of `ProfileStore` give an `Outcome`. A form that needs a sign-out does not save the new address if the phone could not write the sign-out. The session has ended then, and the user can save again. The sign-out stays before the write, because it needs the old profile for the relay and the login provider. A failed write after it thus closes the form of the active profile without a message.
54. The registration at the relay ends before the note, because it needs the token of the relay. If the process ends in these 5 seconds at most, the user is still signed in and all data is still there.
55. The Loki screen brought the one rule for open screens: `OwnedScreens` closes them for another owner, and `OwnProfile` ends for their view models. It replaces the counter of the user changes and `OwnerlessKey` of this follow-up. In contrast to them, it also closes the settings.
56. `SignedOut` is a refusal for each result on a screen, also for a panel and for the query console. A chart thus does not stay under the message that asks for the login.
57. `KeptWriter.retain` reads the kept dashboard list when it runs, up to one minute after its call, and writes a list that waits first. It does not delete an entry that is newer than the list, because the user can have made and starred this dashboard after the answer of the server.
58. The rule for confidential panels is an allow list with `prometheus` and the metric queries of Loki. A deny list misses each new data source plugin, and a wrong entry of the allow list only means that a panel has no kept data. `METRIC_SOURCES` in `ConfidentialContent.kt` is the only place for a further type.
59. The time of a dashboard is outdated if the last query of each panel on the screen failed, also without an error of the whole stack. Grafana can answer while its data source does not. A panel that is not on the screen has no part in it, because the app does not refresh it.
60. `Emptiness` of `core:ui` has the text of each empty list for a new and for an old answer. An old text has the time and never says what is true now. Both functions have a `when` without an `else`, so a new empty list does not compile without its text for an old answer.
61. `ProfileDataTest` looks at each file of the source with a way to the storage of the phone, not at names. The list of the files without data of a profile is short, and a new line in it is visible in a review.
62. A sign-out always ends the session. If the phone cannot write it, `EndedLogins` hides the login until a later write deletes it. This has its own entry and not the one of the data, because the user can sign in again while a store still has old data.
63. "Cannot be read" is a state of its own for the logins. The app shows it in the profile, tells no store of an end and tries again every 5 seconds. If the login could not be read during the sign-out, the app cannot revoke its token at the server, because it does not know the token.
64. A Keystore that does not know the master key gives an error and not a new key set. The same answer is possible during a fault, and a new key set makes all encrypted files useless. The price is a manual step if the key is really gone.
65. The message about data that is left is above all screens and not in the profile, because the end of a session can close the profile.
66. The profile itself is a store of the contract. `ProfileStore.delete` gives no `Outcome`, because a profile with a pending deletion is hidden and the app repeats the deletion. The message above all screens replaces "Profile not deleted".
67. The history of the queries goes at each end, and the saved queries go only with the profile or its address. This is the rule of the Loki screen. It replaces the one of this follow-up, which kept both after the end of a session and deleted both at a sign-out.
68. The queries of a version without users get their user at the start of the app. Before, this happened only at the next write, and a sign-out before it deleted the saved queries.
69. While the phone cannot read a login, `loginNames` still gives the last user. A busy Keystore thus does not close the open screens. At the start of the app there is no last user, and the screens open without one.
70. `KeptContent` and `KeptData` of the watch app are gone. The items of the watch, the values of the widgets and the notifications are stores of the contract in section 4.7 of the base specification, so an end has one list and one order. `ProfileLogins.check` replaces `SurfaceLogins`.
71. A deletion that Google Play services did not do is a debt of the phone (`WatchDebts`) and no failure of the end. The watch can be away for days, and the message about data that is left would stay for this time.
72. The annotations and the alert states of a dashboard are in the snapshot. Section 3 of this specification names the annotations, and section 1 of [the annotations](annotations.md#1-decisions) decides both. The kept alert list already has more about an alert than such a state. `PanelResults` has them in memory and forgets them at each end. An answer that denies the events (status 403 or 404) deletes the kept ones, as it does for a panel. The refresh in the background does not read events, so the kept ones stay from the last time that the dashboard was open.
73. `Panel.isConfidential` has the allow list of this follow-up and the rules of the base for spans, for the panels `logstable` and `traces`, and for a panel that shows the result of another one. A widget thus says "Can only show metrics" and not "Cannot show logs or traces", because it also refuses a source such as MySQL.
74. A panel whose transformation the app does not have gives an error that ends its earlier value (`StackError.isEndOfEarlierValue`), because the old value can be wrong. A kept panel that shows the result of other panels is only valid while none of them changed.
75. A kept dashboard has one format, version 1, because no release had another one. It has the transformations, the sections, the filters and the account that the variables use. A later change of the format needs the next version.
76. The kept choices of the variables are a store of the contract in section 4.7 of the base specification. `ChoiceStore` takes the `Profile` and not only its ID, because the owner of the data also depends on the address. The choices go at a sign-out, with the profile and with another address, and the end of a session by itself keeps them for the same user.
77. The question of a panel decides whether its result still counts: the queries with all values filled in, the time range and the transformations (`questionOf`). A change of a variable that a panel does not use thus keeps its result, on the screen and in the kept dashboard. The annotations count only while the values of all variables are the same, because each query of an annotation can use each variable.
78. While a variable still loads, nothing is written, because the panels that need it have no answer yet. The offline view shows the values of the variables and of the sections with which the panels were read.
79. If a variable of a dashboard has values from log lines, the kept dashboard is deleted and no new one is written. The values are in the titles too, so it is not sufficient to leave out panels.
80. The mark that a panel ignores a filter is a part of its kept result (`unfiltered`). Without it, the offline view would show data of all hosts under the name of one.
81. `OpenDashboard.forget` is the one place that empties an open dashboard for another owner. `KeptDashboardData` and the snapshot store of the variables are gone.
