# Loki logs

Follow-up 1. The app shows the log lines of a Loki data source of Grafana.

## 1. Decisions

- Access: Through the data source proxy of Grafana, the same path as Prometheus (section 4.1).
- Credential: The login of the profile. Loki gets no own URL and no own credential.
- Scope: Log view, filter, detail of a line, links from an alert and a panel, the logs panel type.
- Reference: Section 2.
- Level: From the labels only. The app does not guess a level from the text of a line.
- Query log: One query log for PromQL and LogQL. Each entry has its language (section 4.4).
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
- The way to the feature is always there, as section 4.2 of the base specification says. When the profile has no Loki
  data source, the screen says so and has the button that leads to the profile.
- The app uses these calls below `/api/datasources/proxy/uid/<uid>`:
  `loki/api/v1/query_range`, `loki/api/v1/labels` and `loki/api/v1/label/<name>/values`.
- All calls are GET. The proxy of Grafana refuses POST for Loki with status 403.
- Each call has the header `X-Loki-Response-Encoding-Flags: categorize-labels`, which separates the structured
  metadata from the stream labels. `ApiRequest` has a header field for this. It refuses `Authorization`,
  `Proxy-Authorization`, `Cookie`, `Host`, `Content-Type`, `Content-Length`, `Transfer-Encoding`, `Connection` and
  `Accept-Encoding`, because the login or OkHttp sets them.
- Loki answers a LogQL error with status 400 and plain text. The app shows this text.
- A request has a limit of 500 lines and the direction `backward`. The limit is a setting from 100 to 2000.
  The server can allow fewer lines. Its error text names the maximum, and the app then uses that maximum.
- The list keeps at most 10,000 lines in memory. At this limit it shows a notice and loads no older page.
- `end` of a request is exclusive. The next older page thus starts at the oldest timestamp plus one nanosecond and
  drops the lines that the list already has. The paging of Grafana loses lines with an equal timestamp, so this
  rule is not ported. When one timestamp has as many lines as the largest page of the server or more, the list shows a
  notice that lines can be missing (section 4.6).
- A dashboard panel of type `logs` uses `/api/ds/query` with `maxLines`, as the other panels do.

## 4. Modules

| Module         | Type    | Content                                                                                                                              |
| -------------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------ |
| `core:lezer`   | JVM     | The parser runtime, moved out of `core:query`. PromQL and LogQL use it.                                                              |
| `core:logs`    | JVM     | `LogSource` contract, `LogLine`, `LogStream`, `LogLevel`, the paging, the LogQL parser tables, the selector builder, the level rule. |
| `data:loki`    | JVM     | `LogSource` with `AuthenticatedHttp`, the wire types of Loki.                                                                        |
| `feature:logs` | Android | The log screen, the selector editor, the line detail.                                                                                |
| `core:logview` | Android | The row and the detail of a line. The log screen and the logs panel use the row.                                                     |

`core:dashboard` has the panel type `logs` (section 6.1), and `core:chart` draws it. `testing:fakes` has `FakeLogSource` and `LogSourceContract`.

`feature:logs` is empty. A plugin whose libraries nobody uses fails the dependency analysis, and the test task fails when
Hilt generates sources for a module without tests. Its build script thus has only `dragoneye.android.library`. The
package that adds the first class also adds `dragoneye.android.feature` and the edges in the graph.

### 4.1 The contract

- `LogSource.lines` returns a cold flow. Each collection sends the query, and the flow ends after one page. A live tail
  can later give more pages through the same function.
- `labelNames` and `labelValues` are `suspend` functions, because a list of labels has no tail.
- Each function gets the UID of the data source, because a logs panel can use another one than the profile.
- `LogPage.limit` is the limit that the server permitted. The page is the last one when it has fewer lines than this
  limit. A page with exactly as many lines can also be the last one, and the next page is then empty.
- The time of a line is an `Instant`, which has nanoseconds. The next older page ends at `line.time.plusNanos(1)`.
- `LogLine` has three groups of labels: the labels of its stream, the structured metadata and the labels from a parser
  of the query.
- `LogLevel` has six levels. Section 4.8 has the rule that finds the level of a line.
- A test of `LogSource` gives the contract a `LogServer`, which stores lines. The contract looks only at its own
  streams, so the implementation of `data:loki` can use it against the test stack.

### 4.2 The parser

- The Kotlin runtime reads the tables of `grafana/lezer-logql` 0.4.2 without a change. `LogqlTreeTest` compares the
  trees with those of the JavaScript runtime: 83 cases of that repository, and 245 other queries with the place of each
  node. 217 of these come from the parser tests of Loki, and 51 have an error.
- One input of the tests of Loki is left out, because it has bytes that are not a character.
- To update the grammar, copy the values of the new parser into `LogqlTables` and record `trees.txt` again.

### 4.3 The builder

- `BuilderQuery` has the matchers of the selector, the line filters and the label filters after the pipe.
- `toBuilderQuery()` gives null when the builder cannot show a part of the text. These parts are a parser or another
  stage, `or` in a line filter, the pattern filters `|>` and `!>`, `ip()`, a comparison with a number, a duration or a
  size, more than one condition in a label filter, and a comment. A text with an error or with a wrong escape also gives
  null.
- An empty text and `{}` are the empty builder, because the user starts there.
- The builder writes the line filters before the label filters. The order does not change the result, because a filter
  does not change a line. Loki is faster when the line filters come first.
- All strings get double quotes. Grafana writes backticks after the pipe, but a string in backticks cannot contain one.
- `isRunnable` is false until one matcher does not accept an empty value. It is also false when a name or a regular
  expression is not valid.
- A label can have the name of a stage, for example `json`. The grammar does not read it as a name, so such a query
  cannot go back to the builder.
- `filterFor` and `filterOut` change the text of a query, so they work in both modes. "Filter for" removes a filter
  that is already there, as Grafana does. "Filter out" removes the opposite filter first. Both give null when the text
  has an error or more than one selector.
- A new filter for metadata is behind the last parser, label filter or `label_format`, and before a `line_format`.
- In contrast to Grafana, removing one matcher keeps other matchers for the same label. A condition with `or` does not
  count as the filter.
- When "filter out" leaves a selector without a matcher that Loki needs, the query is not runnable. The log screen must
  show this.

### 4.4 The query log

- An entry without a language is PromQL. The language of a PromQL entry is not written, so an older version of the app can
  still read a file without log queries.
- A log query has no mode (`TABLE` or `GRAPH`), because the lines have only one view.
- Both languages share the 100 places of the history. A saved name is unique in both languages.
- The query console, its completion and its log show only PromQL entries until the log screen can open the others.

### 4.5 The matchers of a PromQL query

`labelMatchersIn` of `core:query` gives the matchers for the action "Show logs".

- It takes the matchers of all selectors of the query and gives each one time. The name of the metric is left out.
- A label with two different `=` values is left out, because no line can have both.
- A label name in quotes is left out, because a label of Loki cannot have such a name.
- The caller resolves the variables of the dashboard first, and leaves out labels that Loki does not know.

### 4.6 The paging

`LogPaging` of `core:logs` has the lines of the list and gives the query for the next page. It is not in `data:loki`,
because the log screen uses it and a feature module does not depend on a data module.

- `next` is the query for the older lines, and `with(page)` adds its answer. Both have no side effect. `next` is null when
  the range has no older line or when the list is full.
- The limit of the next page is the limit of the query plus the number of lines that this page repeats. With a fixed
  limit, a page could have only lines that the list already shows.
- Two lines are the same when the time, the text and all labels are equal. Equal lines are counted, because a
  `line_format` can write the same text two times. The order of the lines with one timestamp has no meaning, since Loki
  gives them in another order when the query is another one.
- `LogPage.limit` tells the paging that the server permits fewer lines than the query asked for. The later pages ask for
  this maximum, so Loki refuses only one request.
- A page that is full and has no new line means that its timestamp has as many lines as the server permits, or more. The
  list continues before this timestamp, and `hasGap` is true. A request with the direction `forward` could give as many
  lines again, but it only moves the problem to a higher number, so the app does not send one. If the
  timestamp has exactly as many lines as the server permits, no line is missing, but the app cannot know this.
- `isFull` is true when the list has 10,000 lines and the range has older ones.
- `LogQuery.LIMITS` has the values that the setting permits, and `LogQuery.DEFAULT_LIMIT` is 500. `LogQuery` accepts other
  limits, because the next page needs a higher one.

### 4.7 The calls of Loki

- `start` and `end` are always in the request, because Loki otherwise reads only the last hours. They are RFC 3339 texts,
  which keep all nanoseconds and need no calculation.
- Loki sorts only the lines of one stream, so `data:loki` puts the streams together, the newest line first. It also sorts
  the names and the values of labels.
- An unknown label gives an answer without `data`, which is an empty list.
- When Loki refuses the limit, `data:loki` reads the maximum from the text and asks one more time. If the text names no
  smaller number, the app shows the text.
- A plain text with status 400 is `StackError.QueryFailed`, also for a time range that is too long. JSON with status 400
  comes from Grafana, for example when the data source has a wrong password. The user cannot correct this with another
  query, so it is `StackError.Server`.
- A metric query gives samples. `data:loki` refuses this answer with `StackError.QueryFailed`.
- A status other than 400 becomes an error in `core:auth`, as for the other data sources: 403 is `Forbidden`, and a
  timeout of Loki is `Server` with its status. `core:auth` reads messages only from JSON, so the plain text of Loki is
  not in the error. When the app itself waits too long, the error is `Unreachable`.
- The error for an unexpected answer has no part of the answer, because an answer has log lines.
- `app` depends on `data:loki`, so Hilt has the binding of `LogSource` before the first screen uses it.

### 4.8 A line

The package `line` of `core:logs` has the rules, and `core:logview` has the row.

- `LogLine.level` reads the labels of the stream, the structured metadata and the labels from a parser. The names of
  the levels are those of Grafana 13.4.0, and the numbers 0 to 7 are the levels of syslog.
- The label `detected_level` decides alone if the line has it. If its value is `unknown`, the line has no level, also
  when it has the label `level`. Grafana has the same rule.
- `fieldsOf(line)` gives the fields of a JSON object, or else the pairs of logfmt. The name of a nested value is its
  path, for example `http.request.id`. An array is one field with its JSON text.
- Words between the pairs of logfmt are not fields. A line with text and pairs thus shows the pairs.
- A line above 256 Ki characters has no fields, because Loki refuses such a line by default. JSON with more than 100
  levels has none either, because the parser would need more stack than a thread has. An object below a path of
  more than 100 characters stays one field. The time and the memory for a line are thus limited.
- `withKeys()` gives each line a key for a lazy list. The key has the time, a hash of the content and a number, because
  two lines can be equal. It is a text, because Android can store only such a key. An older page does not change it.
- `LogLineRow` shows the time with milliseconds, the word for the level, the colour bar and the line. `CRITICAL` and
  `ERROR` have the same colour, and so do `DEBUG` and `TRACE`, so the word is always visible. A line without a level
  has no word and no bar.
- The row shows the first 1000 characters and an ellipsis, because the layout of a line with a megabyte would stop the
  list. The detail must show the full line. In the mode with one line, a line break is a space, and each row scrolls
  on its own.
- The row has no margin at the sides, because a screen and a panel have different ones.
- A caller can leave out the time and the level, because a logs panel has an option for each of them. Without an action, the
  row is not a button and has no minimum height.
- `LogLineSheet` shows the full line, its labels in their three groups and its fields. The user copies a text by selecting
  it. The log screen needs actions for each label, so it can replace this sheet with its own detail.

### 4.9 The data source of a profile

- The profile page has the choice of the Loki data source below the one of Alertmanager, with _None_ as the last entry.
- The app proposes a data source when the page loads the data sources, `lokiUid` is null and `isLokiDeclined` is false.
  This does not depend on the Prometheus data source, so a profile of an older version gets the proposal too.
- `isLokiDeclined` is true only after the user chose _None_. A null alone cannot say this, because an older version
  stored no value.
- A Grafana without Loki changes nothing in the profile, so the app proposes the data source when Loki exists.
- A change of the Grafana URL removes the data source and the choice of _None_. Any other change of the form keeps both.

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
- A dashboard shows a panel of type `logs` with its Loki queries. A tap opens the panel in full screen, as for each other
  panel. An action there opens the log screen with the query after its variables are resolved, and with the data source of
  the panel.

### 6.1 The logs panel

- A panel of type `logs` gets its lines like all other panels, with one request to `/api/ds/query`. The variables, the time
  range of the panel and the refresh thus work without own code. `LogSource` is not a part of it.
- The lines stay the columns of a `Frame` until the panel draws them. `PanelData.logLines()` of `core:dashboard` makes the
  `LogLine`s from the lines of all queries, and the newest line is first.
- `Target.loki` is not null for each query of a Loki data source, in all panel types. Such a query gets the variables in the
  form of the Loki plugin: a variable with one choice stays as it is, and several values become a pattern without
  parentheses.
- The type of the data source comes from the list of Grafana, or else from the variable or the reference in the dashboard. A
  user who cannot list the data sources thus also sees the lines.
- `maxLines` comes from the query, then from the data source, and is 1000 without both. The setting of the log screen does not
  count, because the author of the dashboard chose the number.
- A query of a logs panel is always a range query, because Loki refuses an instant query for lines.
- The panel is not supported when one of its queries has another data source, or when the profile has no Loki data source.
  The app then sends no query, and the placeholder says the reason. A logs panel can use another Loki data source than the
  profile.
- In a dashboard, the panel has a fixed height and scrolls inside, as a table does. A touch opens the panel in full screen.
  There, a touch on a line opens its detail.
- The list starts at the newest line. This is the top, or the bottom when the oldest line is first. After a refresh it shows
  the new lines, unless the user scrolled away.
- The detail stays open when a refresh no longer has its line. Android stores only the key of the line, not its text.

These options of `public/app/plugins/panel/logs` change the panel:

| Option             | Default      | Effect                                              |
| ------------------ | ------------ | --------------------------------------------------- |
| `showTime`         | `false`      | Each line has its time, always with milliseconds.   |
| `showLevel`        | `true`       | Each line has the word and the colour of its level. |
| `wrapLogMessage`   | `false`      | A long line wraps, or it scrolls to the side.       |
| `sortOrder`        | `Descending` | The newest or the oldest line is first.             |
| `enableLogDetails` | `true`       | A touch on a line in full screen opens the detail.  |

The panel ignores the other options:

- `dedupStrategy`: section 7 leaves deduplication out, so the panel shows all lines.
- `timestampResolution`, `fontSize`, `unwrappedColumns`, `prettifyLogMessage` and `syntaxHighlighting`: the row has one
  look, which is the same as in the log screen.
- `showLabels`, `showCommonLabels`, `showLogAttributes`, `displayedFields` and `showFieldSelector`: the labels and the fields
  are in the detail.
- `detailsMode`: the detail is always a sheet.
- `enableInfiniteScrolling`: the panel shows the lines of its queries. The log screen loads older lines.
- `showControls`, `allowDownload` and `showLogContextToggle`: the app does not have these functions.

## 7. Not in this follow-up

- Live tail through the WebSocket of Loki. It is the next step after this follow-up.
- LogQL metric queries as charts.
- Log context (the lines before and after one line), deduplication, download.

The design must not prevent them. `LogSource` thus returns a `Flow` for a query.

## 8. Tests and test stack

- `nix run .#stack` starts Loki and the Loki data source plugin from nixpkgs. The setup script pushes known lines directly to Loki, with the levels
  `info`, `warn` and `error`, as JSON and as logfmt. Grafana gets a provisioned Loki data source.
- The Kotlin parser runtime reads the parser tables of LogQL (section 4.2).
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
- The snapshot of a dashboard leaves out each logs panel. It also leaves out a panel of each other type if one of its
  queries can return a part of a line, because a table, a stat or a state timeline can show a line too. One such query is
  enough, because a server-side expression gives the answer of another query under its own name. Offline, such a panel
  shows _Not in the saved data_.
- A surface has the same rule, because its file is not encrypted. `PanelReader` of `core:dashboard` gives no values for a
  panel whose answer can have a part of a line, and the surface then has nothing to store. The app deletes a value from
  before, for example if the query of the panel changed. The stat widget is the only surface that stores a value of a
  panel. The alerts widget and the tile store counts, and the shortcuts store titles.
- The widget says that it cannot show logs or traces. In its setup, such a panel is in the list with the reason, and the user
  cannot choose it.
- `Panel.isConfidential` in `core:dashboard` is the only function for this rule, which also covers the spans of a trace. `PanelAnswers` calls it for each answer of
  Grafana, before the transformations, because a transformation can take away the column that marks the lines. A panel
  that shows the result of another panel also has the log lines of that one. The snapshot and `PanelReader` both use
  this result.
- The types `logs` and `logstable` count as log lines for each query. A frame with the type `log-lines` or the preferred
  visualisation `logs` also does, for example from Elasticsearch.
- `hasLineContent` in `core:logs` decides this from the syntax tree of the query. `Panel.isConfidential`
  gives it the query as the server got it, with the values of the variables, so a stage in a variable counts too. These
  queries can return a part of a line:
  - A query for lines.
  - A metric query with a stage that makes labels, which are `json`, `logfmt`, `pattern`, `regexp`, `unpack` and
    `label_format`. The function has a list of the stages that make no labels from a line (line filter, label filter,
    `line_format`, `decolorize`, `drop`, `keep`), so a stage that a later version of Loki adds counts too. A
    `label_replace` only uses labels that the query already has, so the stage before it decides.
  - A query that the parser cannot read, for example because it has a variable without a value. A macro as the range, for
    example `[$__auto]`, is not an error, because the Loki plugin replaces it.
  - A query for a data source whose type neither Grafana nor the dashboard gives.
- A metric query with only a selector, filters and the other stages of that list keeps its numbers and its labels in the
  snapshot.
- If the dashboard has a wrong type for the data source and the user cannot list the data sources, the column `tsNs` marks
  the lines. Only the answer shows this, so the setup of the widget lists such a panel as usual, and the widget then says
  that it cannot show logs or traces.
- A line is shown as plain text. The app does not open links in a line by itself.

## 10. Done

The rules "Done means" of `AGENTS.md` apply. Also:

- The log screen with 10,000 lines is tested for scroll on a device. No benchmark module exists, so this is a manual test.
- With a profile without a Loki data source, the log screen says what the profile needs, also when the user changes the
  profile while the log screen is open.
