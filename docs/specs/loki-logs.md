# Loki logs

Follow-up 1. The app shows the log lines of a Loki data source of Grafana.

## 1. Decisions

- The app reads Loki through the data source proxy of Grafana, the same path as Prometheus (section 4.1 of the base
  specification).
- The credential is the login of the profile. Loki gets no own URL and no own credential.
- The scope is the log view, filters, the detail of a line, links from an alert and a panel, and the logs panel type.
- The level comes from the labels only. The app does not guess a level from the text of a line.
- There is one query log for PromQL and LogQL. Each entry has its language (section 4.4).
- An offline snapshot of a dashboard never contains log lines.
- The lines around a line are a screen of `feature:logs` (section 6.2). It asks for one stream and leaves out the filters of the query.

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
- A profile without a choice, for example one of an older version, gets the proposal when its page loads the data sources.
- The way to the feature is always there, as section 4.2 of the base specification says. When the profile has no Loki
  data source, the screen says so and has the button that leads to the profile. This is also true when the user removes the
  data source while the screen is open.
- The app uses these calls below `/api/datasources/proxy/uid/<uid>`:
  `loki/api/v1/query_range`, `loki/api/v1/labels` and `loki/api/v1/label/<name>/values`.
- All calls are GET. The proxy of Grafana refuses POST for Loki with status 403.
- Each call has the header `X-Loki-Response-Encoding-Flags: categorize-labels`, which separates the structured
  metadata from the stream labels. `ApiRequest` has a header field for this. It refuses `Authorization`,
  `Proxy-Authorization`, `Cookie`, `Host`, `Content-Type`, `Content-Length`, `Transfer-Encoding`, `Connection` and
  `Accept-Encoding`, because the login or OkHttp sets them.
- Loki answers a LogQL error with status 400 and plain text. The app shows this text.
- A request has a limit of 500 lines and the direction `backward`. Only the newer lines around a line use `forward`
  (section 6.2). The limit is a setting from 100 to 2000.
  The server can allow fewer lines. Its error text names the maximum, and the app then uses that maximum.
- The list keeps at most 10,000 lines and 16 million characters in memory. At this limit it shows a notice and loads no older page.
- `end` of a request is exclusive. The next older page thus starts at the oldest timestamp plus one nanosecond and
  drops the lines that the list already has. The paging of Grafana loses lines with an equal timestamp, so this
  rule is not ported. When one timestamp has as many lines as the largest page of the server or more, the list shows a
  notice that lines can be missing (section 4.6).
- A dashboard panel of type `logs` uses `/api/ds/query` with `maxLines`, as the other panels do.

## 4. Modules

| Module         | Type    | Content                                                                                                                                                                                                                                                                                   |
| -------------- | ------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `core:lezer`   | JVM     | The parser runtime. PromQL and LogQL use it.                                                                                                                                                                                                                                              |
| `core:logs`    | JVM     | `LogSource` contract, `LogLine`, `LogStream`, `LogLevel`, the paging, the LogQL parser tables, the selector builder, the level rule, the fields of a line, the run of a query, the live tail, the lines around a line (section 6.2), the selector for the labels of an alert (section 6). |
| `data:loki`    | JVM     | `LogSource` with `AuthenticatedHttp` and `AuthenticatedStream`, the wire types of Loki.                                                                                                                                                                                                   |
| `feature:logs` | Android | The log screen, the selector editor, the lines around a line.                                                                                                                                                                                                                             |
| `core:logview` | Android | The row and the detail of a line. The log screen and the logs panel use both.                                                                                                                                                                                                             |

`core:dashboard` has the panel type `logs` (section 6.1), and `core:chart` draws it. `testing:fakes` has `FakeLogSource` and `LogSourceContract`.

`core:queryview` (Android) has the parts that the query console and the log screen share: the query field, the run
button, the period button, the dialog that saves a query, the notes about an error and an old result, and the cards that
lead from one screen to the other. They are in a module of their own, because a feature module cannot use another one.
Section 4.10 has the decisions of the log screen.

### 4.1 The contract

- `LogSource.lines` returns a cold flow. Each collection sends the query, and the flow ends after one page. The live tail
  has a function of its own ([Live tail](log-live-tail.md)).
- `labelNames` and `labelValues` are `suspend` functions, because a list of labels has no tail.
- Each function gets the UID of the data source, because a logs panel can use another one than the profile.
- `LogQuery.direction` decides which lines a page has when the range has more than the limit: the newest ones with
  `BACKWARD`, or the oldest ones with `FORWARD`. The newest line is the first one of a page in both cases.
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
  node. Most of these come from the parser tests of Loki, and some have an error.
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
- When "filter out" leaves a selector without a matcher that Loki needs, the query is not runnable. The log screen
  shows this.

### 4.4 The query log

- An entry without a language is PromQL. The language of a PromQL entry is not written, so an older version of the app can
  still read a file without log queries.
- A query for lines has no mode (`TABLE` or `GRAPH`), because the lines have only one view. A LogQL query for numbers has
  the mode of the console.
- Both languages share the 100 places of the history. A saved name is unique in both languages.
- The completion of the console reads only the entries of its language with a mode. The screen of the query log shows both
  languages, also without a Loki data source. A tap on a LogQL entry opens the console if the entry has a mode, and the log
  screen if it has none.
- The bin of the query log deletes the entries of both languages, because the question names the complete history.
- `FileQueryLogStore` is a `ProfileData` of section 4.7 of the specification, so the app repeats a deletion that failed.
  A sign-out and the end of a session delete the history. The deletion of the profile and another Grafana URL also delete
  the saved queries.
- The file has the queries of each user below the digest of the login name, like the snapshots. The store asks for the
  user inside of the write, so a query that ran before a sign-out is not written after it.
- If the phone cannot read the file, the log is empty, and the store tries again every 5 seconds while a screen reads it.
- The queries of a version without users get the user of the session at the first start. If there is no session, they go
  completely, because nobody knows who made them.
- `AppShell` closes all screens when another owner follows (section 5.2 of the specification). It owns the back stack,
  and the saved state and the view model of a screen belong to its content key. The key has the number of the owner, so
  Navigation 3 deletes all state of the old one. The owner is in the saved state too, and after the end of the process
  no screen opens before the app knows that the user is the same.
- While Android has stopped the app, the saved state is with the system. If the session ends in this time, the old text
  stays there until the app opens again. No screen shows it.
- After a start without a saved state, the app does not know who had the last session. A link that opens then stays for
  each user who signs in next.
- Without a session, an empty result of the console and of the log screen offers the login, because the text and the
  error of the last run went with the session.

### 4.5 The matchers of a PromQL query

`labelMatchersIn` of `core:query` gives the matchers for the action "Show logs".

- It takes the matchers of all selectors of the query and gives each one time. The name of the metric is left out.
- A label with two different `=` values is left out, because no line can have both.
- A label name in quotes is left out, because a label of Loki cannot have such a name.
- The caller resolves the variables of the dashboard first. `selectorFor` of `core:logs` leaves out the labels that Loki does
  not know (section 6).

### 4.6 The paging

`LogPaging` of `core:logs` has the lines of the list and gives the query for the next page. It is not in `data:loki`,
because the log screen uses it and a feature module does not depend on a data module.

- `next` is the query for the next lines in the direction of the first query, and `with(page)` adds its answer. Both have no
  side effect. `next` is null when the range has no other line or when the list is full.
- With `BACKWARD`, the next range ends one nanosecond after the oldest line, because `end` is exclusive. With `FORWARD`, it
  starts at the time of the newest line, because `start` is inclusive. Both ask again for all lines with this time.
- The limit of the next page is the limit of the query plus the number of lines that this page repeats. With a fixed
  limit, a page could have only lines that the list already shows.
- Two lines are the same when the time, the text and all labels are equal. Equal lines are counted, because a
  `line_format` can write the same text two times. The order of the lines with one timestamp has no meaning, since Loki
  gives them in another order when the query is another one.
- `LogPage.limit` tells the paging that the server permits fewer lines than the query asked for. The later pages ask for
  this maximum, so Loki refuses only one request.
- A page that is full and has no new line means that its timestamp has as many lines as the server permits, or more. The
  list continues behind this timestamp, and `gaps` has the number of lines above this place, so the notice is there. A request with the other direction could give as many
  lines again, but it only moves the problem to a higher number, so the app does not send one. If the
  timestamp has exactly as many lines as the server permits, no line is missing, but the app cannot know this.
- `isFull` is true when the list has 10,000 lines or 16 million characters and the range has other ones. `LogCapacity` has
  these two numbers. A list with two ends gives half of them to each. The size counts
  the text and the labels of each line, and the labels of each stream once for each page, because each page has its own
  objects for them. It is a limit of its own, because Loki accepts lines of 256 KB,
  and 10,000 of them need gigabytes. The list then ends before the line that does not fit, but it always has one line.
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
- A metric query gives samples. `data:loki` refuses this answer with `StackError.QueryFailed`. The log screen does not send
  such a query. It shows a card that opens the query console ([LogQL charts](logql-charts.md)).
- A status other than 400 becomes an error in `core:auth`, as for the other data sources: 403 is `Forbidden`, and a
  timeout of Loki is `Server` with its status. `core:auth` reads messages only from JSON, so the plain text of Loki is
  not in the error. When the app itself waits too long, the error is `Unreachable`.
- The error for an unexpected answer has no part of the answer, because an answer has log lines.
- `app` depends on `data:loki`, because this module has the Hilt binding of `LogSource`.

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
  list. The detail shows the full line. In the mode with one line, a line break is a space, and each row scrolls
  on its own.
- A program can write codes for a terminal, and an attacker can write characters that nobody sees or that change the
  order of the text. `visibleText` of `core:model` is for a line: it removes the ANSI codes and shows each other
  control, direction and invisible character as its number, for example `\u202E` or `\U000E0041`. It knows them by the
  Unicode categories for control and format characters and for the half of a character, and has a list of the other
  ones without a picture. A joiner or a variation selector stays where an emoji or a script needs it. Between two
  letters of Latin, Greek or Cyrillic it is visible. `visibleStart` gives the first 1000 characters of this text, for
  the rows and the messages of an error.
- `visibleName` is for a label and a value, because the user chooses or compares them, so two different ones must look
  different. An ANSI code and each white space are numbers too, except U+0020 between two words. A backslash is doubled,
  an empty text is `""`, the text `""` is `\"\"`, and a cut has the length and a checksum of the whole text, for example
  `… [200000 7f83b165]`. The checksum is the start of a SHA-256, so two values with the same start and the same length
  look different too. Each dash except the one of ASCII is a number, and also a sign that the normalization NFC changes,
  for example an accent after its letter, because Loki compares the bytes.
- A letter of Cyrillic or Greek that looks like a Latin one is a number in a word that has letters of two of these
  alphabets, for example `\u0441pu` for a `cpu` with a Cyrillic first letter. A word ends at a space, a dash, a dot or an
  underscore. `Imitations.kt` has the table, a small part of UTS 39. A name in one alphabet stays readable, also next to
  a Latin word (`node_диск`), and so does a unit such as `kΩ`.
- Two differences stay hidden by decision, because a number would make usual names unreadable. The first one is a whole
  word or a sign with the picture of another one: the Russian word `сахар` has only letters with a Latin twin, and the app
  cannot know which word the user expects. This also applies to the letters of other alphabets and to twins in the same
  alphabet, such as `I` and `l` in some fonts. The second one is a joiner or a variation selector where an emoji or a
  script needs it. The actions to copy give the exact text.
- `visibleLabel` is for `LabelChips` of `core:ui`, which shows the labels of alerts, silences, rules and targets. It is as
  `visibleName`, but a backslash stays single, because systemd writes one into the names of its units. The text `\u202E`
  thus looks the same as the sign.
- `visibleQuery` is for a query and for the chips of the builder, which have a part of a query. In contrast to
  `visibleName`, it keeps line breaks, tabs and backslashes, because they belong to the language, and it leaves out the
  white space at both ends, which has no effect.
- `LogTextTest` of the architecture tests refuses another text of Loki in `feature:logs`, `core:logview`, `RunProblem`
  and `QueryRow`. The query, the buttons and the actions to copy have the exact text. A selection has the text as the
  app shows it.
- The row has no margin at the sides, because a screen and a panel have different ones.
- A caller can leave out the time and the level, because a logs panel has an option for each of them. Without an action, the
  row is not a button and has no minimum height.
- `LogLineDetail` shows the full line, its labels in their three groups and its fields. `LogLineSheet` shows it in a sheet.
  The log screen and the logs panel use the same component. Without the parameter `onFilter`, as in a panel, a label has
  only the action to copy.
- The button _Show surrounding lines_ is next to the one that copies the line (section 6.2). It is a parameter too, so a
  caller without a screen behind it leaves the button out.

### 4.9 The data source of a profile

- The profile page has the choice of the Loki data source below the one of Alertmanager, with _None_ as the last entry.
- The app proposes a data source when the page loads the data sources, `lokiUid` is null and `isLokiDeclined` is false.
  This does not depend on the Prometheus data source, so a profile of an older version gets the proposal too.
- `isLokiDeclined` is true only after the user chose _None_. A null alone cannot say this, because an older version
  stored no value.
- A Grafana without Loki changes nothing in the profile, so the app proposes the data source when Loki exists.
- A change of the Grafana URL removes the data source and the choice of _None_. Any other change of the form keeps both.

### 4.10 The log screen

Navigation:

- The key is `LogsKey(link: LogLink? = null)`. The link `LogSearch(expression, window, source)` has the LogQL text, a
  `TimeWindow` with the last hour as its default, and the UID of a data source. Section 6 has the other link. A key with a
  link runs its query at once and is a screen above the others with a back button. `LogsKey()` is the destination of the navigation.
- `source` is for a panel with another data source than the profile. It counts only for the profile that is active when
  the screen opens, because a UID of one Grafana has no meaning in another one.
- `LogsKey()` is always in the navigation. Without a data source, the screen says so and has the button that leads to the
  profile. The query history shows LogQL entries for the same reason, also without a data source.

Query:

- The state has one text. The builder is a view of this text and not a second state. The mode changes only when the user
  touches the switch or when another part of the app sets a text that the builder cannot show. Typing never changes it, so
  the field does not disappear while the user writes.
- The builder button is off while the builder cannot show the text, and a line below the field says so.
- The names and the values in the picker come from Loki with the period and with the other matchers, if Loki accepts
  these as a selector. Loki lists only labels with a line in the period, so the user can also write a name or a value.
- A name that the grammar cannot read as a label, for example `json`, is not in the list (section 4.3).
- A value from the list ends the choice for `=` and `!=`. For a regular expression it becomes one more alternative with
  its special characters escaped, and a button ends the choice.
- The app runs a query only after a tap: on the button, on a filter of the detail or on a link. A change in the builder
  does not run it, because each change would be a request and an entry in the history.
- Another period runs the visible query again if the text is still the one that ran. It makes no new entry in the history,
  and neither does a pull or the restore after the end of the process.
- "Filter for" and "filter out" change the query of the visible lines and not the text in the editor, because the user
  sees the label on one of these lines. They then run the query. If Loki would refuse it, the new query is only in the
  editor, with the reason below it.
- The field has no completion, because the picker has the names and the values.

Lines:

- `LogRuns` of `core:logs` runs the query and loads the older lines. It is a JVM class, so `LogRunsStackTest` of
  `data:loki` runs the steps of the screen against the test stack.
- The lines stay while the next query runs and when it fails. A note above them then names their query.
- The editor is the first item of the list and scrolls away with it. On a phone, a fixed editor would leave half of the
  height for the lines.
- The end of the list loads older lines alone. After an error it waits for a tap.
- The notice about missing lines is at the place where they can be missing, and not above the list.
- Wrap and limit are in the sheet _Display and limit_. They count for all profiles, and `core:device` stores them in
  `logs.json`. The limit is one of 100, 200, 500, 1000 and 2000. A new limit counts from the next run, because the pages of
  one list need the same limit.
- An error `AnswerTooLarge` means that the lines of one request have more than 16 MB. A lower limit, a shorter period or a
  filter helps.
- `LogRuns` reads the limit at the start of each run, so it also counts for a log screen that was open before the change.
- The view model has the owner that it started with (section 5.2 of the [specification](../spec.md)). For another profile,
  Grafana URL or user it makes no request, also for a link that never ran. The data source of a link thus stays for the
  whole life of the view model, also after an edit of the profile.
- The screen has no filter for the level of its own. "Filter for" on the label of the level is this filter.

Detail:

- A window from 840 dp shows the detail next to the list, and a smaller one shows a sheet. The back gesture closes the
  pane or the sheet before it leaves the screen.
- `rememberOpenLine` of `core:logview` decides which line is open, for the log screen and the logs panel. The line stays
  until the user closes it, also when the next lines come without it. Only the key is stored. If the first lines after a
  restart do not have it, the key goes, so a later list does not open the detail by itself.
- The text is a lazy list of parts with at most 2000 characters, because the layout of a line with a megabyte would stop the
  app. The user can select the text of one part. The button copies the whole line.
- For a text above 10,000 characters, a background thread makes the parts and reads the fields, because this work would
  stop the main thread. The labels and the button are there from the start, and the text follows.
- The row of a label or a field shows the first 1000 characters of its name and of its value. The action copies the whole
  value. `Fact` of `core:ui` has a limit of 10,000 characters for all screens.
- A line above 256 Ki characters cannot be copied, because Android refuses such a large message to the clipboard.
- The fields of JSON and logfmt have only the action to copy, because a filter for them needs a parser in the query. The
  labels of a parser are in a group of their own and have both filters.

## 5. Log screen

- The screen is a destination of the navigation, next to the query console.
- The selector editor has two modes. The builder mode has one chip per label matcher, with the label
  names and values from Loki. The text mode has a LogQL field. A change from the builder mode to the text
  mode keeps the query. The other direction is possible only when the query is a stream selector
  with line filters and label filters.
- A selector needs at least one matcher that does not accept an empty value, which is a rule of Loki. The builder
  disables the run button until one exists.
- A line filter field adds `|=` with the text. A switch changes it to a regular expression (`|~`).
  RE2/J checks it, as for each matcher (`isRegex` of `core:alerts`). It has the syntax of Loki, so both accept a brace
  without a backslash. If RE2/J refuses the text, the field shows an error and the filter cannot be added.
- The time range uses the time range picker of the dashboards.
- The list shows the time, the level as a colour bar and the line. Lines wrap, and a setting changes this
  to one line with horizontal scroll.
- The level comes from the label `detected_level`, then from the label `level`. A line without both has no level.
  `detected_level` can be a filter only after the pipe, not in the stream selector.
- The end of the list loads the next older lines. Pull to refresh loads the newest ones.
- A tap on a line opens its detail: the full line, all labels and the structured metadata. Each label has
  the actions "filter for" and "filter out". For structured metadata, the action adds a label filter after the pipe, which the builder mode shows next to the line filters. The line and each value can be copied.
- A line that is JSON or logfmt shows its fields as a list in the detail. Grafana has no such function, so this is own code with own tests.
- The query log of section 6.3 of the base specification also keeps the log queries. An entry has its language, and section 4.4 says which screen opens it.
- The empty, loading and error states use the components of `core:ui`. A LogQL error shows the message of Loki.

## 6. Links

- The detail of an alert has the action "Show logs". It opens the log screen with a selector from those labels of the alert
  that Loki also has as label names, and a time range around the start of the alert.
- Each panel in full screen that has a query for the Prometheus of the profile has the action "Show logs". It uses the label
  matchers of the first of these queries (section 4.5) and the period of the panel. The action exists only if the profile
  has a Loki data source.
- A dashboard shows a panel of type `logs` with its Loki queries. A tap opens the panel in full screen, as for each other
  panel. An action there opens the log screen with the query after its variables are resolved, and with the data source of
  the panel.

The rule for the labels:

- The rule is in the JVM module `core:logs`: `Alert.logMatchers()`, `Alert.logPeriod` and `LogSource.selectorFor()`. The
  log screen, and not the screen before it, asks Loki for its label names. The link thus opens at once, and a slow or failed
  answer has the loading and error states of the log screen.
- `alertname` and `severity` are left out. They describe the alert, and a stream with the label `severity` means the level
  of its lines. A label with an empty value is left out too.
- The period is from 1 hour before the start of the alert to 15 minutes after it. The cause is often before the start,
  because a rule can wait before it fires. The list shows the newest line first, so a short time after the start keeps the
  cause near the top. The period is fixed and does not move with the clock.
- Loki gives its label names for this period. The selector has the matchers whose label is in the list and that the grammar
  can read. The app does not compare the values, because this needs one request for each label. If Loki has the label with
  another value, the screen shows that no line matches, and the user can change the matcher in the builder.
- If no label is left, or if each matcher also accepts a stream without its label, the log screen does not open an empty
  selector. It names the labels of the link, and a button opens the builder with the same period.
- The state is over when the query is written or when the user opens the builder. After the end of the process, the app
  does not ask Loki for the labels again and keeps the text of the user.

The way to the log screen:

- `LogsKey(link: LogLink? = null)` has one of two links. `LogSearch` has a finished query, and `RelatedSearch` has matchers
  that need the rule above. Both have a period.
- `DashboardViewer.logs()` of `core:dashboard` says what a panel can open, with the values of the variables: `PanelLogs.Lines`
  for each query of a logs panel, or one `PanelLogs.Related` for a Prometheus query. `app` makes the key from it.
- The actions are in the app and thus behind its lock. They use `FeatureLinks` of `app`, as all other links between two
  screens. The log screen is above the screen that opened it, and the back gesture shows this screen.
- The action of a panel is in the menu of the top bar, because the bar already has three icons. A logs panel with several
  queries has one entry for each of them.
- "Show logs" of an alert is also there without a Loki data source, as section 4.2 of the base specification says. The log
  screen then leads to the profile. A panel does not have the action in this case, because its menu has no other entry.
- A notification has no action "Show logs". Android shows three actions, and section 6.2 of the base specification uses them
  for acknowledge, silence and open. A touch on the notification leads to the alert, which has the action.
- A panel of another type has no "Show logs" for a Loki query. If the query gives numbers, the button for the query console
  opens it there ([LogQL charts](logql-charts.md)).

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
- The detail follows the rule of the log screen (section 4.8).
- A panel of type `logstable` has the same queries and the same detail, and its lines are in a table
  ([Panel types](panel-types.md#logs-table)).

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
- `showControls` and `allowDownload`: the app does not have these functions.
- `showLogContextToggle`: the detail of each line has the button _Show surrounding lines_, also if the option is off.

### 6.2 The lines around a line

The screen shows the lines of one stream before and after a line, also those that the query hides. `SurroundingRuns` of
`core:logs` loads them, and `feature:logs` has the screen.

The way to the screen:

- The button is in the detail of a line, in the log screen and in a panel in full screen. The panel can have the type `logs`
  or `logstable`.
- `feature:dashboards` does not know the screen. Its link gives a `LinePlace` to `app`, which opens `SurroundingKey` of
  `feature:logs`, as for "Show logs". This needs no new module, and only one feature has the screen.
- A panel gives the data source of the query that the line comes from. If a panel has several queries, `PanelData.sourceOf`
  finds it by the `refId` of the frame.
- The screen is above the one that opened it. The back gesture leads to the same place in the list, because the state of the
  list is in the entry below.
- The button in the top bar opens the log screen with the selector and with the period from the oldest to the newest line
  that the screen shows.

What is stored:

- `LinePlace` has the UID of the data source, the labels of the stream, the time and two checksums: one of the text and one of
  the structured metadata. It has no text and no metadata, because Android keeps the key of a screen outside of the app.
- After the end of the process, the screen loads the lines again. The checksums find the open line between others with the
  same time.
- If Loki gives the line with another text, for example because the query has a `line_format`, the screen marks a line
  of this time. It prefers one with the same metadata.

The selector:

- It has the labels of the stream and not the structured metadata or the labels of a parser. With `categorize-labels`, Loki
  gives the three groups separately. An older Loki ignores the header and puts all of them into the labels of the stream.
- The app thus asks Loki for its label names from one hour before the line to one hour after it, and leaves out each label
  that is not in the answer. This is the rule of `selectorFor`, which "Show logs" of an alert uses too.
- If the query makes a label with the name of a label of Loki, an older Loki gives its new value, and the screen has no line
  of the stream. If no label is left, the screen says so.
- A stream that has all labels of the selector and one more matches too. LogQL can exclude it only with the names of its
  other labels, which the app does not know. Grafana does the same.

The lines:

- There are two lists with one seam, one nanosecond after the open line. The older list has the range from 7 days
  before the line to the seam, with the direction `backward`. The newer one starts at the seam, with the direction
  `forward`. `start` is inclusive and `end` is exclusive, so each line is in exactly one of them. The open line and all
  lines with its time are in the older list.
- The newer list ends 7 days after the line, or 5 minutes after the clock of the phone if this is earlier. The clock of
  the phone can be behind the one of the server. 7 days keep the request below `max_query_length` of Loki.
- Each request has 100 lines, and `LogPaging` continues both lists (section 4.6). If more lines than one page have the
  time of the open line, the older list loads pages until the open line is there.
- Each list has half of the limit for the memory.
- An error of the older list at the start is the error of the screen, because the open line is missing. An error of the
  newer list is only at its end. An end with an error has a button that tries again.
- Each end has a button to load more, or a text: no newer lines until now, no lines in the 7 days, or the list is full.
- The open line is in the middle at the start. Lines that come at the top do not move the visible ones, because the list
  keeps the key of its first visible line.
- The title has the program and the host of the stream, from the first label that exists of `service_name`, `app`, `job`,
  `container`, `unit` and others, and of `host`, `instance`, `node`, `pod` and others.
- A tap on a line opens its detail, without the filters and without the button for the surrounding lines.

## 7. Not included

- Deduplication, download.

The [live tail](log-live-tail.md) and the [LogQL charts](logql-charts.md) have their own files.

## 8. Tests and test stack

- `nix run .#stack` starts Loki and the Loki data source plugin from nixpkgs. The setup script pushes known lines directly to Loki, with the levels
  `info`, `warn` and `error`, as JSON and as logfmt. Grafana gets a provisioned Loki data source.
- The Kotlin parser runtime reads the parser tables of LogQL (section 4.2).
- Unit tests: the selector builder with escaping, the level rule,
  the wire types against recorded responses, paging without a duplicate and without a lost line when two
  lines have the same timestamp.
- `stackTest`: labels, values, a query with a line filter, paging, a LogQL error, a Viewer login. `AlertLogsStackTest` of
  `core:logs` goes from an alert of the stack to its known lines, and `PanelToLogsStackTest` of `core:dashboard` from a panel.
- The smoke test checks the Loki data source through Grafana.
- Screen images: the list with all levels, the detail, the builder, each state, a wide window.
- User documentation: a page "Logs" with images, and the profile page names the Loki data source.

## 9. Security

- A log line is data of the user. The app does not write a line, a query or a label value to the Android log.
- Log lines are not stored on the device. The query log stores the query text only.
- The saved state of the lines around a line has the labels, the time and checksums of the line (section 6.2). It has no text.
- The snapshot of a dashboard leaves out each logs panel. It also leaves out a panel of each other type if one of its
  queries can return a part of a line, because a table, a stat or a state timeline can show a line too. One such query is
  enough, because a server-side expression gives the answer of another query under its own name. Offline, such a panel
  shows _Only metrics are saved_. The fill of the kept data and the refresh in the background do not query it.
- A surface has the same rule, because its file is not encrypted. `PanelReader` of `core:dashboard` gives no values for a
  panel whose answer can have a part of a line, and the surface then has nothing to store. The app deletes a value from
  before, for example if the query of the panel changed. The stat widget and the chart widget are the only surfaces that
  store values of a panel. The alerts widget and the tile store counts, and the shortcuts store titles.
- The widget says that it can only show metrics. In its setup, such a panel is in the list with the reason, and the user
  cannot choose it.
- `Panel.isConfidential` in `core:dashboard` is the only function for this rule, which also covers the spans of a trace.
  `PanelAnswers` calls it for each answer of Grafana, before the transformations, because a transformation can take away
  the column that marks the lines. A panel that shows the result of another panel also has the log lines of that one.
  `SnapshotWriter`, `PanelFill` and `PanelReader` use it.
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
- A query for another data source counts too, unless its type is in the list of [the offline state](offline.md#3-what-the-device-keeps).
- A metric query with only a selector, filters and the other stages of that list keeps its numbers and its labels in the
  snapshot.
- If the dashboard has a wrong type for the data source and the user cannot list the data sources, the column `tsNs` marks
  the lines. Only the answer shows this, so the setup of the widget lists such a panel as usual, and the widget then says
  that it can only show metrics.
- A line is shown as plain text. The app does not open links in a line by itself.
