# Live tail of logs

The log screen shows new lines as soon as Loki has them.

## 1. Decisions

- The app uses the WebSocket `loki/api/v1/tail` of Loki through the data source proxy of Grafana, as all other calls of
  the log screen. Loki gets no own address and no own login.
- The app does not use Grafana Live. The Loki plugin has a stream for it, but only behind the feature flag
  `lokiExperimentalStreaming` and with an interface called `v2alpha`.
- A normal query gives the first lines, and the WebSocket gives only the lines after them. Loki says that the lines
  that a tail sends from the past can be incomplete.
- A tail never hides that lines are missing. Loki drops lines for a slow client, and the list then has a notice.
- Lines stay in memory only, as before.
- _Live_ is a button of its own next to the period, and new lines are at the top, as in a query.
- In the background, the tail pauses. On return, a query fills the gap. No service runs while the app is closed.
- The screen stays on while the tail runs.
- Only the log screen has a live tail.

## 2. How Loki behaves

Measured on 2026-12-30 with Loki 3.7.11, Grafana 13.4.0 and Caddy, the versions and the configuration of the test stack.

| Case                                         | Result                                                                          |
| -------------------------------------------- | ------------------------------------------------------------------------------- |
| Token of a service account, role Viewer      | The connection opens, and a new line arrives.                                   |
| Header for the label groups                  | Works. A line has `structuredMetadata` and `parsed`, as in a query.             |
| Wrong token                                  | Status 401 before the connection opens.                                         |
| Error in the query                           | Status 400 with the text of Loki, before the connection opens.                  |
| Query that gives numbers                     | Opens, then closes with code 1011 and `only log selector is supported`.         |
| Too many tails                               | Opens, then closes with 1011 and `max concurrent tail requests limit exceeded`. |
| End of the permitted time                    | Closes with 1011 and `reached tail max duration limit`.                         |
| Request without the header `Upgrade`         | Status 400 with only `Bad Request`. A reverse proxy can cause this.             |
| 10,000 lines in half a second                | 9,965 lines arrived, and 35 were in `dropped_entries`.                          |
| 12,000 lines, client waits 50 ms per message | 7,873 arrived and 4,027 were reported as dropped. 100 were not reported.        |

From the source code of Loki 3.7.11:

- The default limits are 10 tails at the same time for each tenant and 1 hour for each tail.
- A message has at most 100 lines. Loki keeps 10 messages for a slow client, and names at most 1,000 dropped lines in
  one message. The number of dropped lines is thus a minimum.
- Loki sends a ping each second, also without a new line. The radio of the phone therefore does not sleep during a tail.
- `limit` (default 100) counts only for the lines from the past, and `start` is one hour ago by default.

## 3. Behaviour

Start and stop:

- The button _Live_ is next to the period button. It is off when the query cannot run or gives numbers.
- _Live_ runs the query for the chosen period, and then opens the tail. The query is in the history one time.
- During the tail, the button _Run_ is _Stop_. A line below it says _Live_ and the number of lines per second, or
  _Connecting_, or _Waiting for the network_.
- _Stop_ keeps the lines. A change of the query, the period or a filter from the detail of a line runs the new query and
  continues the tail. A text in the editor that did not run changes nothing.
- A period with a fixed end has no tail. _Live_ then changes the period to the last hour.

The list:

- The newest line is first, as in a query. A late line goes to its place by time.
- The list follows new lines while the user is at the newest one. After a scroll or with an open detail, the list does
  not move. A button shows the number of waiting lines and goes to the newest one.
- The list changes at most 4 times per second, so a fast log does not stop the drawing.
- The limits of the list stay: 10,000 lines and 16 million characters. A tail removes the oldest lines. If more lines wait
  than the list can hold, the oldest waiting ones go, and a notice is at this place.
- For `dropped_entries`, the notice _Loki left out at least N lines_ is at the time of the drop. A filter helps.
- TalkBack does not read each new line. It reads the start, the end and an error of the tail.

The connection:

- After a lost connection, the app tries again after 1, 2, 4, 8, 16 and then each 30 seconds. Without a network, it waits
  for the network. After 10 minutes without success, it stops and shows the error with _Retry_.
- After `reached tail max duration limit`, the app connects again at once and says nothing.
- After each new connection, a normal query fills the gap. If the gap has more lines than the list can hold, the notice for
  missing lines is there.
- `max concurrent tail requests limit exceeded` ends the tail. The message says that too many tails are open on this Loki.
- `Bad Request` after a query that worked means that a proxy does not forward WebSockets. The message says this and links
  to the documentation.

In the background:

- The tail pauses 5 seconds after the app leaves the foreground, so a rotation or a short look at another app does not
  close it. On return, the app connects again and fills the gap.
- The screen stays on while the tail runs and the log screen is visible.
- The app lock, another screen of the app and the end of the session close the connection. Another profile or a sign-out
  also removes the lines, as before.

## 4. In the code

`core:auth`:

- A new contract `AuthenticatedStream` next to `AuthenticatedHttp`. `open(profile, request)` gives a flow with the
  messages, and its last element is the reason for the end. The caller never sees the token.
- `Transport` opens the WebSocket with the same client, so the certificates, the rule against redirects and the errors stay
  the same. Status 401 renews the token one time, as in `SessionHttp`.
- Grafana checks the token only when the connection opens. The app thus closes the connection itself when the session or
  the user ends.
- The listener waits until the caller has read a message. A slow phone then slows the connection, and Loki drops and counts
  the lines. The app does not collect messages without a limit.
- The client sends a ping each 30 seconds, because it otherwise does not see a dead connection.

`core:logs`:

- `LogSource.tail(profile, source, expression, since)` gives a flow of `LogTail`: `Open`, `Lines(lines, dropped)` and
  `Ended(error)`. It is a function of its own. `LogPage` has a limit and an end, which a tail does not have. This replaces
  the sentence in section 4.1 of [Loki logs](loki-logs.md) that `lines` can also give a tail.
- `LogPaging` gets `withNewer(lines)`, which sorts, removes repeated lines and removes the oldest ones at the limit. The rule
  for equal lines is the one of `with(page)`.
- A new class `LiveRuns` has the steps query, tail, gap and the waiting times. It has no Android and gets its clock from
  outside, so the tests need no real time.
- `since` is the time of the newest line and not one nanosecond later, because more lines can have this time.

`data:loki` implements `tail` and shares the parser of the streams with `lines`. `feature:logs` has the button, the state
line and the button for waiting lines. No new module is necessary.

## 5. Not included

- A live tail in a logs panel, in a widget or on the watch. _Show logs_ of a panel opens the log screen with its query.
- A notification for a new line. This is the task of an alert rule.
- A pause button. A scroll stops the movement, and _Stop_ ends the tail.
- A setting for `delay_for`. The list puts a late line in its place.

## 6. Tests

- `LiveRuns` with a fake source: a gap after a lost connection, equal timestamps, a late line, each reason for the end, the
  waiting times, the background, and a full list.
- `LogSourceContract` for `tail`, against the fake and against the test stack.
- `Transport` with a server of the test: 101, 400, 401 with a renewed token, a redirect, an untrusted certificate, a server
  that is silent, and a sign-out during the tail.
- `stackTest`: a Viewer gets a new line through Caddy and Grafana. A second Loki limit of 2 tails shows the error of the
  third one. A script sends the lines, because the stack has only old ones.
- Screen images: live, waiting lines, dropped lines, no network, and a wide window.
- On a phone: a fast log with 100 lines per second, the change between Wi-Fi and mobile data, and the battery for 10 minutes.

## 7. Documentation

- The page "Logs" gets a section about the live tail with an image.
- The same section says that a reverse proxy before Grafana must forward WebSockets, with an example for nginx. Caddy needs no
  setting. The error in the app links to it.

## 8. Security

- The rules of section 9 of [Loki logs](loki-logs.md) apply. No line, query or reason for the end goes to the Android log.
- The query is in the address of the WebSocket, as for a normal query, so the access log of a proxy can have it.
