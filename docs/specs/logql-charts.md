# LogQL charts in the query console

The query console runs LogQL queries that give numbers, and shows them as a graph or a table.

## 1. Decisions

- The console runs a LogQL query as a dashboard with one panel, as it does for PromQL. There is no second client for the
  results. The drawing, the step and the errors are the ones of a dashboard.
- Numbers belong to the console, and lines belong to the log screen. Each of the two screens links to the other one.
- The user chooses the language. The app cannot detect it, because a text such as `sum(rate({job="nginx"}[5m]))` is valid
  in both languages.
- The completion has labels, values, functions and parsers. It does not read lines to find more labels.
- The console has no builder for LogQL. The builder of the log screen makes only queries for lines.

## 2. How Grafana behaves

Measured on 2026-12-30 with Loki 3.7.11 and Grafana 13.4.0 of the test stack, with `/api/ds/query` and the role Viewer.

| Query                      | Result                                                                  |
| -------------------------- | ----------------------------------------------------------------------- |
| `queryType: range`         | One frame for each series, type `timeseries-multi`, as from Prometheus. |
| `queryType: instant`       | One frame for each series, type `numeric-multi`.                        |
| `[$__auto]`, range         | Becomes the step, for example 15 seconds.                               |
| `[$__auto]`, instant       | Becomes the whole period, for example 3,600 seconds.                    |
| `[$__interval]`, instant   | Becomes the step, so the table is often empty.                          |
| `[$__rate_interval]`       | Status 400, because Loki does not know this macro.                      |
| `legendFormat: __auto`     | Each series has the name `__auto`.                                      |
| `legendFormat` empty       | The name is `{job="nginx"}`.                                            |
| A query for lines, instant | Status 400: `log queries are not supported as an instant query type`.   |
| A query for lines, range   | One frame with the lines and no numbers.                                |

## 3. Behaviour

The language:

- Connected buttons _PromQL_ and _LogQL_ are above the field. The last choice stays for the screen. A new console starts with
  PromQL.
- Each language keeps its own text, so a change of the language loses nothing. The mode and the period are the same for both.
- A change of the language does not run a query. The old result stays until the next run, with the note about its query.
- Without a Loki data source, _LogQL_ shows the message of the log screen and the button that leads to the profile. A query
  from a link or from the history stays in the field, and does not run.

The result:

- _Table_ sends an instant query, and _Graph_ sends a range query. The table has the value first, then the labels.
- The period counts for both modes if the query has `$__auto`, because the table then has the whole period. The period
  button is
  thus also visible for a table in LogQL.
- The names of the series have only the labels that are different, as the names of PromQL series have.
- An empty result says that no line matches the query. This is different from a series with the value 0.
- An error shows the text of Loki, for example for more than 500 series.
- A query with `$__rate_interval` shows a note before the run: LogQL has `$__auto` for this. The note does not disable
  _Run_.

Queries for lines:

- If the query in the console gives lines, _Run_ sends nothing. A card says _This query gives log lines_, and its button
  opens
  the log screen with the query and the period. The history gets no entry. If the user saves such a query, the entry has no
  mode, so it opens the log screen.
- If the query in the log screen gives numbers, the card says _This query gives numbers_, and its button opens the
  console as a
  graph with the query, the period and the data source. This replaces the English error of the app.
- The syntax tree decides this. A text with an error goes to Loki, because the message of Loki is better.

Completion:

- The list has the label names and values from Loki, the functions for ranges and aggregations, the parsers and filters, the
  durations and `$__auto`. It opens and closes as for PromQL.
- Names and values are for the chosen period and the other matchers of the selector.
- A label that a parser adds, for example with `json`, is not in the list. Loki finds these only if it reads lines.
- If Loki does not answer, the functions and parsers are still there, together with the error.

Links and history:

- A panel with a Loki query for numbers has the action that opens it in the console, as a panel with a Prometheus query
  has. This also applies to a Loki data source that is not the one of the profile, because the link has the UID.
- The history and the saved queries have these queries as LogQL with the mode table or graph. A tap opens the console. A
  LogQL entry without a mode has lines and opens the log screen, as before.
- An older version of the app opens such an entry in the log screen, and shows its error for numbers.

## 4. In the code

`core:query`:

- `ConsoleQuery` gets `language: QueryLanguage = PROMQL` and `source: String? = null`. The defaults keep the saved state
  and the backups valid. `source` is the UID of a data source from a link, with the rule of `LogSearch`: it only counts
  for the profile that is active when the screen opens. The view model belongs to its owner and makes no request for
  another one.
- `Console.target` makes a target for each language. For LogQL it sets `LokiOptions`. The target keeps the legend
  `__auto`, so the app makes the names from the labels. `GrafanaPanelQueries` sends an empty `legendFormat` in this case,
  because Loki does not know `__auto`. A dashboard with this value then has better names too.
- `withRun` and `withSaved` write the language of the query.
- `LogqlCompletion` is next to `PromqlCompletion`, behind the interface `QueryCompletion`. Both share `CompletionList`,
  `TypedText` and the functions of `CompletionEntries.kt`. `data:loki` provides it, as `data:prometheus` provides the one
  for PromQL, so `data:loki` depends on `core:query`. `core:query` gets the dependency on `core:logs` for the grammar and
  `LogSource`. `core:dashboard` already depends on `core:logs`, so there is no circle. The graph in section 4.3 of the
  base specification changes.

`data:grafana`: `QueryAnswerParser` joins the series to one table only for Prometheus. An instant answer of Loki also has
one frame for each series, and a table would show only the first one. The rule thus also applies to a LogQL target with
the format `table`, which only the console sets. The parser of a dashboard resets the format of a Loki query, because
Grafana ignores it there.

`core:logs`: `placeIn` finds the place of the cursor in the syntax tree. It is own code on the grammar, and no port of the
Loki plugin. A function `resultOf(query)` gives lines, numbers or unknown. `hasLineContent` uses it, so there is one rule.

`core:dashboard`: `PanelDetails.expressionsOf` also gives the Loki queries for numbers. `PanelExpression.lokiSource` is
the UID of their data source, and it is null for PromQL. `core:dashboard` cannot use `QueryLanguage`, because
`core:query` depends on it.

`feature:query` has the buttons, the draft for each language and the card. Both cards and the state without a Loki data
source are in `core:queryview`, because the log screen has them too. `QueryRuns` changes the texts of a LogQL result with
`visibleName` and `visibleText`, so the chart and the table show each hidden character as its number. `app` connects both
links in `FeatureLinks`.

The functions and parsers come from the LogQL documentation and the grammar 0.4.2. Their descriptions are own texts, so
`NOTICE.md` has no entry for them.

## 5. Not included

- A bar chart with the number of lines above the log list. The label for the level and the cost of this second query need
  their
  own decision.
- A builder for LogQL queries with numbers.
- Several queries in one chart, and a query with PromQL and LogQL.

## 6. Tests

- `Console`: the exact request for each language and mode, with an empty `legendFormat` for LogQL.
- `QueryAnswerParser`: an instant answer with three series is one table with three rows.
- `resultOf` with the queries of `LogqlTreeTest`: lines, numbers, and a text with an error.
- `LogqlCompletion`: each place of the cursor, a half-written label, a failure of Loki, and a selector in a function.
- The history: an entry of each language and mode opens the correct screen. A file of version 0.2.0 stays readable.
- `stackTest`: a Viewer gets a graph and a table from the known lines, with the correct names and numbers. `$__auto` has
  the whole
  period in the table. A LogQL error shows the text of Loki.
- Screen images: graph, table, completion, no data source, and both cards.

## 7. Documentation

- The page "Query console" gets a section about LogQL with an image, with `$__auto` and the limits of the completion.
- The page "Logs" names the link to the console.
- Section 6.3 of the base specification and section 7 of [Loki logs](loki-logs.md) change with the implementation.

## 8. Security

- Labels from a parser are parts of log lines. The console stores no result, so nothing new is on the phone.
- The rules for snapshots and widgets do not change.
