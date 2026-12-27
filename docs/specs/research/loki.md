# Research for the follow-up "Loki logs"

Marks: **[run]** = I ran it and saw the result. **[read]** = I read the source. **[assumed]** = not checked.
No file in `/home/user/dragoneye` was changed and Gradle was not run.

The live test: Loki 3.7.11 and Grafana 13.4.0 with the Loki plugin 13.2.5, all from the nixpkgs of the flake, on
ports 13100 and 13000. Lines were pushed with curl. Both processes are stopped. The scripts are
`x.sh` and `y.sh` in `/tmp/claude-0/s/775010713321/scratchpad/loki-ref/live`.

## Decisions that the spec still needs

1. **Parser runtime.** Move the ported Lezer runtime from `core:query` to a new module `core:lezer`, or put LogQL into `core:query`. Recommended: `core:lezer`, so that `core:logs` does not depend on the PromQL console.
2. **Request headers.** `ApiRequest` gets a `headers` field, or the app cannot tell stream labels from structured metadata in a response. Recommended: add it.
3. **Query log.** A separate log for LogQL, or a new mode in the PromQL log. Recommended: a separate log (section B.5).
4. **Level without a label.** Grafana 13.4.0 no longer guesses the level from the text by default. Recommended: do the same and drop that rule from the draft.
5. **Snapshots.** A logs panel must be left out of the saved dashboard, or section 8 of the draft must change. Recommended: leave it out.

## A. Reference sources

### A.1 Versions

| Source                                    | Version                  | Licence                                                         | Use                                    |
| ----------------------------------------- | ------------------------ | --------------------------------------------------------------- | -------------------------------------- |
| `grafana/grafana-loki-datasource`         | tag `v13.2.5` (e1c13be9) | AGPL-3.0                                                        | selector, filters, builder, fixtures   |
| `grafana/grafana`                         | tag `v13.4.0`            | AGPL-3.0, `packages/grafana-data` and `panelcfg.cue` Apache-2.0 | level, logs panel, paging, proxy       |
| `grafana/lezer-logql`                     | tag `v0.4.2`             | Apache-2.0                                                      | LogQL grammar and its trees            |
| `grafana/loki`                            | tag `v3.7.11` (56f8c86a) | AGPL-3.0, `pkg/loghttp` Apache-2.0                              | HTTP API, response types, parser tests |
| Prometheus plugin, already in `NOTICE.md` | 13.2.5                   | AGPL-3.0                                                        | export of the label matchers           |

**The Loki data source is not in Grafana 13.4.0 [read].** It has its own repository, like the Prometheus plugin.
The nixpkgs of the flake has 13.2.5 [run], so that is the version to pin.

Local copies: `.../scratchpad/loki-ref/{ds,loki,lzsrc,lz0.4.2}` and `.../scratchpad/reference/grafana`.

### A.2 What we take from each file

`grafana/grafana-loki-datasource`:

| Path                                    | What                                                                           | Tests to port                                                    |
| --------------------------------------- | ------------------------------------------------------------------------------ | ---------------------------------------------------------------- |
| `src/languageUtils.ts`                  | escaping of a label value and of a regular expression                          | `languageUtils.test.ts`                                          |
| `src/modifyQuery.ts`                    | add and remove a label filter, add a line filter                               | `modifyQuery.test.ts`                                            |
| `src/datasource.ts` `toggleQueryFilter` | "filter for" toggles, "filter out" first removes the `=` matcher               | `datasource.test.ts` [test file not read]                        |
| `src/querybuilder/parsing.ts`           | text to builder                                                                | `parsing.test.ts`, only the cases for selectors and line filters |
| `src/querybuilder/LokiQueryModeller.ts` | builder to text                                                                | its test                                                         |
| `src/lineParser.ts`                     | is a line JSON or logfmt                                                       | `lineParser.test.ts`                                             |
| `src/LanguageProvider.ts`               | hidden labels `__aggregated_metric__`, `__tenant_id__`, `__stream_shard__`     | none                                                             |
| `pkg/loki/api.go`                       | parameters, header, error text                                                 | none                                                             |
| `pkg/loki/test_non_dataplane/*.json`    | recorded responses: streams, structured metadata, parse errors, warning, empty | the files themselves                                             |

`grafana/grafana`:

| Path                                                          | What                                                         |
| ------------------------------------------------------------- | ------------------------------------------------------------ |
| `packages/grafana-data/src/types/logs.ts`                     | the names of each level and the numbers 0 to 7               |
| `public/app/features/logs/utils.ts` + `utils.test.ts`         | `getLogLevelFromKey`, sort by milliseconds, then nanoseconds |
| `public/app/features/logs/logsModel.ts` (about line 423)      | which label gives the level, the level colours               |
| `public/app/features/logs/components/infiniteScrollUtils.ts`  | range of the next page, as a contrast (A.4)                  |
| `public/app/features/logs/logsFrame.ts`, `legacyLogsFrame.ts` | the frame of a logs panel                                    |
| `public/app/plugins/panel/logs/panelcfg.cue`                  | options of the panel                                         |
| `public/app/features/explore/state/query.ts`, about line 310  | how Explore changes a query to another data source           |
| `pkg/api/pluginproxy/ds_proxy.go` + `ds_proxy_test.go`        | what the proxy passes and refuses                            |

`grafana/loki`: `docs/sources/reference/loki-http-api.md`, `pkg/loghttp/{query,entry}.go` with their tests,
`pkg/util/httpreq/encoding_flags.go`, `pkg/util/server/error.go`, `pkg/validation/limits.go`,
`pkg/logql/syntax/{parser,lex}_test.go` for valid and invalid queries, `cmd/loki/loki-local-config.yaml`.

### A.3 The API as it behaves through the Grafana proxy

All of this is [run] against the versions above, unless marked.

- `query_range` with GET works, also for a user with the role Viewer. `end` is exclusive.
- **POST is refused**: HTTP 403, `non allow-listed POSTs not allowed on proxied loki datasource`. This also protects `push`. A Viewer also gets 403 for DELETE. The app thus uses GET only.
- A GET with a query of 60,000 characters passed. A reverse proxy in front of Grafana can have a lower limit [assumed].
- Without the header `X-Loki-Response-Encoding-Flags: categorize-labels`, Loki merges the structured metadata into `stream`. With it, a value has a third element: `["<ns>", "<line>", {"structuredMetadata": {...}, "parsed": {...}}]`, and `data.encodingFlags` names the flag. Grafana forwards the header.
- **Errors of Loki are `text/plain` with status 400**, not JSON. Example: `parse error at line 1, col 12: syntax error: unexpected $end, expecting } or , |`.
- Errors that come from Grafana itself are JSON with `message`. A wrong credential of the data source gives HTTP 400 with the text "Authentication to data source failed" [read].
- An unknown label gives `{"status":"success"}` **without `data`**.
- A selector needs at least one matcher that does not accept an empty value. `{}` and `{job=~".*"}` are errors.
- Default server limits, from the error texts: 5000 lines and a range of 30d1h. The API default for `limit` is 100 [read].
- A metric query gives `resultType` `matrix`, which the log screen must refuse with a clear message.
- `detected_level` exists without configuration, because Loki 3 adds it as structured metadata. It gave `error` for `the error counter is 0` and `unknown` for `panic: boom`.
- `{detected_level="error"}` finds nothing. `{job="x"} | detected_level="error"` works.
- `labels` accepts a `query` with a selector. In my test it still gave all labels, but each stream had the same names, so that test does not show the narrowing.

### A.4 Paging

Grafana takes the timestamp of the oldest line as the next `end` [read]. As `end` is exclusive, it loses the other lines with that
timestamp if the page was cut between them. In the test, 10 lines had one timestamp: `end = t` gave 0 of them, and `end = t + 1` gave 10.

The rule for the app:

1. The next page has `end = oldest + 1` and `limit = page size + number of shown lines with the timestamp "oldest"`.
2. Drop the lines that are already shown. Compare timestamp, labels, metadata and line, and count equal ones, because `line_format` can make two lines equal.
3. The end is reached when Loki gives fewer lines than `limit`.
4. If `limit` would exceed the maximum of the server, continue with `end = oldest` and show a notice that lines are missing.

I ran steps 1 to 3 with a page size of 4 and 12 lines: all 12 arrived, none was lost. Step 4 was not run.
Timestamps are nanoseconds and need a `Long`, not a `Double` or an `Instant` of milliseconds.

### A.5 Level

1. If the line has a severity field, use it. Otherwise use **`detected_level`, then `level`** [read]. The draft has the other order.
2. Look the value up without regard to case. Numbers 0 to 7 are the syslog levels.
3. The search for a level word in the line is deprecated in Grafana 13.4.0 and behind the flag `grafana.logLevelInference`, which is off by default [read].

### A.6 JSON and logfmt fields

Grafana 13.4.0 does not split a line into fields for its detail [read]. It shows the labels and fields that Loki returned.
The field list of the draft is thus our own feature. JSON can use kotlinx.serialization, and logfmt needs a small own reader.
`LOGFMT_REGEXP` in `lineParser.ts` is a usable start, with the tests of that file.

### A.7 LogQL grammar

`@grafana/lezer-logql` 0.4.2 has the same table format (14) as the PromQL grammar that the app already ports. The ported runtime
follows `@lezer/lr` 1.4.10, the version that this package also asks for [read]. With that JavaScript runtime the grammar parses selectors,
line filters, `or`, parsers, label filters and incomplete queries [run]. It uses no dialects, no dynamic precedence and no external
tokenizer [run]. **That the Kotlin port reads these tables is [assumed]**, and it is the first thing to prove.

The trees for the test can be recorded like the PromQL ones, from `test/expression.txt` and the queries of `parser_test.go`.

### A.8 "Show logs" from a Prometheus query

Three steps [read]: the Prometheus plugin exports the matchers (`language_provider.ts` `exportToAbstractQuery`, `language_utils.ts`
`extractLabelMatchers`), the Loki plugin removes those whose label Loki does not know (`datasource.ts` `importFromAbstractQueries`), and
`abstractQueryToExpr` writes the selector.

- `__name__` is exported and must be dropped. The label filter does that when Loki has labels.
- `abstractQueryToExpr` does not escape values. The app must.
- If Loki returns no label names, Grafana keeps all matchers. The app should show the builder instead of a query that finds nothing.
- Correlations are a different feature that an administrator configures. They are not needed.

### A.9 nixpkgs

[run] `grafana-loki` 3.7.11, `grafanaPlugins.loki` 13.2.5, `grafana` 13.4.0, `grafana-alloy` 1.22.1. **`promtail` was removed** and its
evaluation fails. No agent is needed: a script with curl and jq that posts to `/loki/api/v1/push` is enough (HTTP 204). It must post to
Loki directly, because the proxy refuses it.

## B. Implementation

### B.1 Reused without a change

- Login, token refresh, TLS: `AuthenticatedHttp` (`core:auth`), `ParserThreads`, `Outcome`, `StackError.QueryFailed`.
- Matchers: `LabelMatcher` (`core:alerts`). It has the four operations, the RE2 syntax and the same escaping as LogQL.
- Time: `TimeWindow` and `rangeAt` (`core:dashboard`), `TimeButton`, `TimeSheet`, `TimeWindow.text` (`core:chart`).
- UI: `ProfileFeed`, `FeedScaffold`, `RefreshBox`, `ErrorCard`, `EmptyState`, `ListWithDetail`, `ScrollingChipRow`, `LabelChips`, `ChoiceSheet`, `ConnectedChoice`, `SeverityLook` (`core:ui`).
- Models to follow: `ConsoleViewModel`, `QueryDraft`, `QueryRuns` (`feature:query`), `ProxyLabelQueries` and `PrometheusModule` (`data:prometheus`).
- Tests: `FakeAuthenticatedHttp`, `testing:stack`, `testing:screens`.

### B.2 Reused with a change

| File or type                                                                                            | Change                                                                                                                  |
| ------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------- |
| `core/auth/.../ApiRequest.kt`, `http/ServerRequest.kt`                                                  | field `headers`, which must refuse `Authorization`                                                                      |
| `core/auth` `Answer.message()`                                                                          | a plain-text error with a status other than 400 has no message today. For 400 the caller already gets the body          |
| `PrometheusApi`, `AlertmanagerApi`                                                                      | both build the proxy address. Extract it into `core:auth` before a third copy exists, which jscpd would probably report |
| `core/model/Profile.kt`                                                                                 | `lokiUid: String? = null`. The default is necessary, because `StoredFormatTest` reads old stored profiles               |
| `feature/settings/.../profile/{ProfileViewModel,SourcesSection,SourcesState}.kt`, `form/ProfileForm.kt` | the third picker and its proposal                                                                                       |
| `core/query/lezer/*`                                                                                    | moves to `core:lezer`, `internal` becomes `public`                                                                      |
| `core/query`                                                                                            | new public function: the matchers of a PromQL expression, over `SelectorLabels.kt`                                      |
| `core/dashboard` `PanelContent`                                                                         | new type `Logs` with the panel options                                                                                  |
| `app/.../shell/Destinations.kt`, `navigation/FeatureLinks.kt`, `Screens.kt`                             | the destination and the links                                                                                           |
| `feature/alerts` `AlertLinks`, `AlertSections.kt`                                                       | the action "Show logs"                                                                                                  |
| `testing/fakes/SampleProfile.kt`, `testing/stack/TestStack.kt`                                          | the Loki UID                                                                                                            |

### B.3 New

- `core:lezer`: the runtime.
- `core:logs`: `LogSource`, `LogPage`, `LogLine`, `LogLevel`, `LineFields`, `LogqlGrammar`, `LogqlTables`, `LogSelector` (builder model, reader, writer), `LogPaging`.
- `data:loki`: `LokiApi`, `ProxyLogSource`, `LokiAnswerParser`, `LokiModule`.
- `feature:logs`: screen, builder, line detail, navigation keys.
- `testing/fakes`: `FakeLogSource`, `LogSourceContract`.
- `docs/src/logs.md`.

Proposed contract. The code base has `suspend` functions with `Outcome` for requests, so a page is not a `Flow`. Live tail gets its own function later:

```kotlin
interface LogSource {
    suspend fun lines(profile: Profile, request: LogRequest): Outcome<LogPage>
    suspend fun labelNames(profile: Profile, range: TimeRange, selector: String?): Outcome<List<String>>
    suspend fun labelValues(profile: Profile, range: TimeRange, label: String, selector: String?): Outcome<List<String>>
}
```

`LogRequest` has the source UID, because a dashboard panel can use another Loki source than the profile.

### B.4 The logs panel of a dashboard

There is no panel registry. `PanelContent` is a sealed interface, and a new type must be handled in `PanelContentParser.kt` (`data:grafana`),
`PanelChart.kt`, `ZoomableChart.kt`, `DescribeChart.kt`, `data/PanelFields.kt` (`core:chart`), `PanelBands.kt`, `PanelCard.kt`, `LargePanelHeight.kt` and
`PanelResultView.kt` (`feature:dashboards`).

The panel can keep the existing way through `/api/ds/query` [run]:

- The frame has the fields `labels`, `Time`, `Line`, `tsNs`, `labelTypes` and `id`. `tsNs` has the full nanoseconds, and `labelTypes` marks each label as `I` (indexed) or `S` (structured metadata), without the header.
- The Prometheus options that `GrafanaPanelQueries.resolvedOptions` adds to each target with an `expr` do no harm.
- **Without `maxLines` the plugin gives 100 lines**, so the app must send it.
- Errors are JSON here.

This way is not proposed for the log screen: exact nanosecond borders (`startNs`, `endNs`) exist only since plugin 13.2.2 [read], and an older
Grafana would lose lines while paging.

A row of a log line is shown by the log screen and by the panel. Feature modules may not depend on each other, so the row belongs in `core:chart`.

### B.5 Query log

`QueryLog` stores the expression and a mode (`TABLE`, `GRAPH`) but no language. A LogQL query in it would open in the PromQL console.
A new mode would change each `when` over the mode in `core:query` and `feature:query`. A second store of the same type for LogQL avoids that,
but the list UI is in `feature:query`, and `feature:logs` may not use it. The first version can show the last log queries as chips in the log
screen, which needs no shared list.

### B.6 Test stack

- `nix/stack.nix`: add `loki` to `grafanaPlugins`, because the built plugin directory has only `prometheus` [read]. Add the process `loki` and the process that writes lines. `/ready` answered after about 16 s [run], so the probe needs that time.
- `dev/stack/loki.yml`: the configuration of my live test works: one process, `filesystem`, schema v13, `reporting_enabled: false`.
- `dev/stack/grafana/provisioning/datasources/datasources.yml`: type `loki`, uid `loki`.
- `dev/stack/grafana/dashboards/`: a dashboard with a logs panel.
- `scripts/stack-test.sh`: the check of `/api/datasources` compares the whole list with `==`, so it **fails as soon as Loki exists**. Change it in the same commit. Add checks for labels, a query, a LogQL error and the refused POST through `endpoint`.
- The writer needs at least 12 lines with one timestamp in two streams, so that the paging test can fail. `stack-test-lib.sh` has 310 of 400 lines.

## C. Errors and gaps in the draft

| Section | Problem                                                            | Correction                                                                                                                                    |
| ------- | ------------------------------------------------------------------ | --------------------------------------------------------------------------------------------------------------------------------------------- |
| 1       | the data source is not part of Grafana 13.4.0                      | name the plugin 13.2.5                                                                                                                        |
| 2       | "profile editor lists the data sources"                            | the picker is on the profile page (`SourcesSection`)                                                                                          |
| 2       | "selects the default one"                                          | `ProfileViewModel.propose` runs only while `prometheusUid` is empty, so an existing profile never gets a proposal. It needs its own condition |
| 2       | not said that the app needs a header and may use only GET          | add both                                                                                                                                      |
| 2       | `series` is listed                                                 | nothing in the draft uses it. Remove it                                                                                                       |
| 2       | 100 to 2000 lines                                                  | the server can allow fewer. Its 400 text says so                                                                                              |
| 3       | no LogQL parser and no module for the runtime                      | `core:lezer`, `core:logs`                                                                                                                     |
| 4       | order of the level labels, search in the text                      | A.5                                                                                                                                           |
| 4       | text to builder only for "plain stream selector with line filters" | "filter for" on structured metadata adds `\| key="value"`. The builder must also accept label filters, or it closes after that action         |
| 4       | "Each label has the actions"                                       | the action depends on the kind of the label: stream label in the selector, others after the pipe                                              |
| 4       | an empty selector is not described                                 | A.3: at least one matcher that does not accept an empty value                                                                                 |
| 4       | no maximum for the loaded lines                                    | paging has no end. Set a limit for the memory, for example 10,000 lines                                                                       |
| 4       | the query log keeps log queries                                    | B.5                                                                                                                                           |
| 5       | "a tap opens the log screen with the query"                        | the panel can use another Loki source, and its query can have variables. Pass the resolved query and the source UID                           |
| 5       | no result if no label of the alert exists in Loki                  | open the builder with a notice                                                                                                                |
| 6       | `LogSource` returns a `Flow`                                       | B.3                                                                                                                                           |
| 7       | "without a lost line"                                              | needs the rule of A.4. The way of Grafana does not pass this test                                                                             |
| 8       | "Log lines are not stored on the device"                           | `PanelExecution.keepSnapshot` stores the data of each panel of a starred dashboard (encrypted). Exclude logs panels                           |
| 9       | "no trace of the feature"                                          | `Destinations.DEFAULT` is a fixed list. It must depend on the active profile, also when the profile changes while the log screen is open      |
| 9       | "macrobenchmark"                                                   | none exists. `testing:baselineprofile` only records a profile                                                                                 |

`docs/spec.md` needs changes in 4 (diagram), 4.1, 4.2, 4.3, 6.1, 6.3, 7.3, 9.5 and 13.

## D. Module graph for section 4.3

New lines:

```
feature:logs       ──▶ core:logs, core:alerts, core:chart, core:dashboard, core:ui, core:model
data:loki          ──▶ core:auth, core:logs, core:model
core:logs          ──▶ core:lezer, core:alerts, core:model
core:lezer         (no project dependency)
```

Changed lines:

```
app                add feature:logs, data:loki, core:logs
core:query         add core:lezer
core:chart         add core:logs    (the row of a log line)
core:device        add core:logs    (line limit, wrapping, last log queries)
feature:dashboards add core:logs    only if it uses a type of it directly
```

`TimeRange` is in `core:model`, so `core:logs` does not need `core:dashboard`. The architecture test compares the graph with the build scripts.
Add an edge only in the package that uses it.

## E. Work packages

| No. | Content                                                                                                                      | Owns                                                                                                    | After                      |
| --- | ---------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------- | -------------------------- |
| 0   | spec corrections, `Profile.lokiUid`, `ApiRequest.headers`, shared proxy address, empty modules, `LogSource`, `FakeLogSource` | `core/auth`, `core/model`, `settings.gradle.kts`, `docs/spec.md`, `testing/fakes`, `core/logs` contract |                            |
| 1   | Loki in the test stack, writer, smoke test                                                                                   | `nix/stack.nix`, `dev/stack`, `scripts/stack-*`                                                         | 0 (needs only the UID)     |
| 2   | `core:lezer`, LogQL grammar, selector reader, writer and changes, matchers of a PromQL query                                 | `core/lezer`, `core/query`, `core/logs/.../logql`                                                       | 0                          |
| 3   | `data:loki`: answers, errors, paging, `stackTest`                                                                            | `data/loki`, `core/logs/.../paging`                                                                     | 0, its `stackTest` after 1 |
| 4   | picker and proposal of the data source                                                                                       | `feature/settings`                                                                                      | 0                          |
| 5   | level, JSON and logfmt fields, the row of a line                                                                             | `core/logs/.../line`, `core/chart/.../logs`                                                             | 0                          |
| 6   | log screen, builder, detail, stored settings                                                                                 | `feature/logs`, `core/device`                                                                           | 2, 5                       |
| 7   | logs panel, no snapshot of it                                                                                                | `core/dashboard`, `data/grafana`, `core/chart`, `feature/dashboards`                                    | 5                          |
| 8   | destination, links from alert and panel, user documentation, images, `AGENTS.md`                                             | `app`, `feature/alerts`, `docs/src`                                                                     | 4, 6, 7                    |

Packages 1 to 5 can run in parallel, then 6 and 7. Three files are shared: `NOTICE.md` (2, 3, 5, 7), `docs/spec.md` 4.3, and `libs.versions.toml`.
One agent should merge these. Package 2 starts with the proof that the Kotlin runtime reads the LogQL tables, because the builder depends on it.

## F. Not checked

- The LogQL tables in the Kotlin runtime (A.7).
- Older versions of Grafana, of the plugin and of Loki. Structured metadata and `detected_level` need Loki 3, or 2.9 with configuration [assumed].
- Loki with more than one tenant. The data source of Grafana adds the tenant header itself [assumed].
- The proxy with an OIDC login. My test used basic authentication. The existing smoke test covers OIDC for Prometheus on the same path.
- Paging against a Loki with several ingesters, where the order of lines with one timestamp could change between requests. It was stable over three requests in my test.
- The scroll performance with 2000 lines.
