# Loki logs

Follow-up 1. The app shows the log lines of a Loki data source of Grafana.

## 1. Decisions

- Access: Through the data source proxy of Grafana, the same path as Prometheus (section 4.1).
- Credential: The login of the profile. Loki gets no own URL and no own credential.
- Scope: Log view, filter, detail of a line, links from an alert and a panel, the logs panel type.
- Reference: Section 2.
- Level: From the labels only. The app does not guess a level from the text of a line.
- Query log: One query log for PromQL and LogQL. Each entry has its language.
- Snapshots: An offline snapshot of a dashboard never contains log lines.

## 2. Reference sources

| Source                            | Version | Licence    | Use                                         |
| --------------------------------- | ------- | ---------- | ------------------------------------------- |
| `grafana/grafana-loki-datasource` | 13.2.5  | AGPL-3.0   | Query builder, label handling.              |
| `grafana/grafana`                 | 13.4.0  | AGPL-3.0   | Level from labels, logs panel, proxy.       |
| `grafana/lezer-logql`             | 0.4.2   | Apache-2.0 | The LogQL grammar and its parser tables.    |
| `grafana/loki`                    | 3.7.11  | AGPL-3.0   | The HTTP API, parser tests that are ported. |

Since Grafana 13 the Loki data source is a plugin and not a part of Grafana. The test stack pins the version
of nixpkgs. Section 9.5 of the base specification applies to each ported file.

## 3. Access

- A profile has an optional Loki data source. The profile editor lists the data sources of type `loki`
  and selects the default one, as it does for Prometheus.
- A profile that exists before this follow-up gets the proposal when it loads its data sources the next time.
- The feature is hidden when the profile has no Loki data source. The navigation thus reads its destinations
  from the profile and is not a fixed list.
- The app uses these calls below `/api/datasources/proxy/uid/<uid>`:
  `loki/api/v1/query_range`, `loki/api/v1/labels` and `loki/api/v1/label/<name>/values`.
- All calls are GET. The proxy of Grafana refuses POST for Loki with status 403.
- Each call has the header `X-Loki-Response-Encoding-Flags: categorize-labels`, which separates the structured
  metadata from the stream labels. `ApiRequest` gets a header field for this. It refuses the header `Authorization`.
- Loki answers a LogQL error with status 400 and plain text. The app shows this text.
- A request has a limit of 500 lines and the direction `backward`. The limit is a setting from 100 to 2000.
  The server can allow fewer lines. Its error text names the maximum, and the app then uses that maximum.
- The list keeps at most 10,000 lines in memory. At this limit it shows a notice and loads no older page.
- `end` of a request is exclusive. The next older page thus starts at the oldest timestamp plus one nanosecond and
  drops the lines that the list already has. The paging of Grafana loses lines with an equal timestamp, so this
  rule is not ported. When one timestamp has more lines than the limit, the list shows a notice that lines are missing.
- A dashboard panel of type `logs` uses `/api/ds/query` with `maxLines`, as the other panels do.

## 4. Modules

| Module         | Type    | Content                                                                                                                  |
| -------------- | ------- | ------------------------------------------------------------------------------------------------------------------------ |
| `core:lezer`   | JVM     | The parser runtime, moved out of `core:query`. PromQL and LogQL use it.                                                  |
| `core:logs`    | JVM     | `LogSource` contract, `LogLine`, `LogStream`, `LogLevel`, the LogQL parser tables, the selector builder, the level rule. |
| `data:loki`    | JVM     | `LogSource` with `AuthenticatedHttp`, the wire types of Loki.                                                            |
| `feature:logs` | Android | The log screen, the selector editor, the line detail.                                                                    |

`core:dashboard` gets the panel type `logs`. `testing:fakes` gets a fake `LogSource` with a contract test.

## 5. Log screen

- The screen is a destination of the navigation, next to the query console.
- The selector editor has two modes. The builder mode has one chip per label matcher, with the label
  names and values from Loki. The text mode has a LogQL field. A change from the builder mode to the text
  mode keeps the query. The other direction is possible only when the query is a stream selector
  with line filters and label filters.
- A selector needs at least one matcher that does not accept an empty value, which is a rule of Loki. The builder
  disables the run button until one exists.
- A line filter field adds `|=` with the text. A switch changes it to a regular expression (`|~`).
- The time range uses the time range picker of the dashboards.
- The list shows the time, the level as a colour bar and the line. Lines wrap, and a setting changes this
  to one line with horizontal scroll.
- The level comes from the label `detected_level`, then from the label `level`. A line without both has no level.
  `detected_level` can be a filter only after the pipe, not in the stream selector.
- The end of the list loads the next older lines. Pull to refresh loads the newest ones.
- A tap on a line opens its detail: the full line, all labels and the structured metadata. Each label has
  the actions "filter for" and "filter out". For structured metadata, the action adds a label filter after the pipe, which the builder mode shows as its own chip row. The line and each value can be copied.
- A line that is JSON or logfmt shows its fields as a list in the detail. Grafana has no such function, so this is own code with own tests.
- The query log of section 6.3 also keeps the log queries. An entry has its language and opens in the screen of that language.
- The empty, loading and error states use the components of `core:ui`. A LogQL error shows the message of Loki.

## 6. Links

- The detail of an alert has the action "Show logs". It opens the log screen with a selector from those
  labels of the alert that Loki also has as label names, and a time range around the start of the alert.
  When no label of the alert exists in Loki, it opens the builder with a notice.
- A time series panel with a Prometheus query has the action "Show logs" with the label matchers of its
  first query and the time range of the dashboard.
- A dashboard shows a panel of type `logs` with its Loki queries. A tap opens the log screen with the
  query after its variables are resolved, and with the data source of the panel.

## 7. Not in this follow-up

- Live tail through the WebSocket of Loki. It is the next step after this follow-up.
- LogQL metric queries as charts.
- Log context (the lines before and after one line), deduplication, download.

The design must not prevent them. `LogSource` thus returns a `Flow` for a query.

## 8. Tests and test stack

- `nix run .#stack` starts Loki and the Loki data source plugin from nixpkgs. The setup script pushes known lines directly to Loki, with the levels
  `info`, `warn` and `error`, as JSON and as logfmt. Grafana gets a provisioned Loki data source.
- The first work package proves that the Kotlin parser runtime reads the parser tables of LogQL. The builder depends on it.
- Unit tests: the selector builder with escaping, the level rule,
  the wire types against recorded responses, paging without a duplicate and without a lost line when two
  lines have the same timestamp.
- `stackTest`: labels, values, a query with a line filter, paging, a LogQL error, a Viewer login.
- The smoke test checks the Loki data source through Grafana.
- Screen images: the list with all levels, the detail, the builder, each state, a wide window.
- User documentation: a page "Logs" with images, and the profile page names the Loki data source.

## 9. Security

- A log line is data of the user. The app does not write a line, a query or a label value to the Android log.
- Log lines are not stored on the device. The query log stores the query text only.
- A line is shown as plain text. The app does not open links in a line by itself.

## 10. Done

The rules "Done means" of `AGENTS.md` apply. Also:

- The log screen with 10,000 lines is tested for scroll on a device. No benchmark module exists, so this is a manual test.
- A profile without a Loki data source shows no trace of the feature, also when the user changes the profile while the log screen is open.
