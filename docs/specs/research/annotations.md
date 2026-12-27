# Research: annotations and alert state changes on charts

Marks: **run** = I executed it and saw the output. **read** = I read the source at the named version.
**assumed** = not confirmed. No build, test or test stack was run. The repository was only read, during a merge of
another agent, so line-level details can move.

## A) Reference sources

### grafana/grafana v13.4.0 (nixpkgs of flake.lock has 13.4.0, read)

AGPL-3.0-only, except `packages/grafana-{data,ui,runtime}` and `kinds` (Apache-2.0).

- `pkg/api/annotations.go` (read)
  - GET `/api/annotations`: from, to, limit (default 100), dashboardUID, panelId, tags (repeated), matchAny, type.
  - POST `{dashboardUID, panelId, time, timeEnd?, text, tags}`. Empty text gives 400, no permission 403, success
    `{"message":"Annotation added","id":N}`.
  - PUT replaces text and tags. PATCH ignores an empty text and a zero time. DELETE by ID.
  - GET `/api/annotations/tags?limit=` gives `result.tags[{tag,count}]`.
- `pkg/services/annotations/annotationsimpl/xorm_store.go` (read)
  - Filter `epoch <= to AND epoch_end >= from`. A point has epoch_end = epoch. Swapped ends are corrected.
  - Order is epoch_end DESC, then the limit. The oldest are dropped without a sign.
  - `timeEnd: 0` in PUT keeps the old end. Range to point thus needs `timeEnd = time`.
  - An update never changes the author.
- `pkg/services/annotations/models.go` (read): id, dashboardUID, panelId, time, timeEnd, text, tags, login, email,
  avatarUrl, newState, prevState, data. All are left out when empty.
- Permissions: `pkg/api/accesscontrol.go`, `ossaccesscontrol/dashboard.go`, `pkg/api/dashboard.go` (read)
  - Dashboard View includes annotations:read. Dashboard Edit includes create, write and delete.
  - Organisation annotations: Viewer reads, Editor writes.
  - The server does **not** limit edit or delete to the author.
  - `/api/dashboards/uid/:uid` gives `meta.annotationsPermissions.dashboard.{canAdd,canEdit,canDelete}` for this user
    and this dashboard. It is the only source that needs no guess about the role.
- `dashboard-scene/scene/setDashboardPanelContext.ts` (read): create needs an enabled built-in query and canAdd.
- `plugins/datasource/grafana/datasource.ts` (read): the built-in source `-- Grafana --` calls `GET /api/annotations`,
  not `/api/ds/query`. Type `dashboard` sends dashboardUID. Type `tags` needs a tag and expands variables. Old fields
  outside `target` are migrated. `timeRegions` is calculated in the browser.
- `DashboardModel.ts addBuiltInAnnotationQuery` (read): adds the built-in query when none has `builtIn: 1`. Its `hide:
true` hides only the switch, not the annotations.
- `packages/grafana-ui/src/utils/colors.ts` (read): DEFAULT_ANNOTATION_COLOR = `rgba(0, 211, 255, 1)`.
- `DashboardQueryRunner/utils.ts` (read): pending yellow, alerting red, ok green, no data grey. A region needs timeEnd
  and time != timeEnd.
- `plugins/panel/timeseries/plugins/AnnotationsPlugin.tsx`, `utils.ts` (AGPL, read)
  - Drawn in the uPlot `draw` hook, clipped to the plot. Dash [5,5], width 2, area opacity 0.1.
  - 5 px triangle for a point, 5 px bar for a region, at least 5 px wide (`getAnnoRegionBoxStyle`).
  - A new annotation takes `posToVal(cursor.left)`, the raw time and not a sample.
  - Take: geometry and `getAnnoRegionBoxStyle` with its tests in `utils.test.ts`. The state timeline uses it too.
- `features/annotations/api.ts` (read): the new annotation API is behind `grafana.kubernetesAnnotationsClient`,
  default off.

### grafana/scenes v9.3.0 (Apache-2.0, read; version from the package.json of Grafana 13.4.0)

`packages/scenes/src/querying/layers/annotations/`: `filterAnnotations.ts` with `filterAnnotations.test.ts`, and the
removal of duplicates in `utils.ts`. Port both with the tests.

### grafana/grafana-prometheus-datasource v13.2.5 (these files are AGPL-3.0-only, read)

`packages/grafana-prometheus/src/annotations.ts` with `annotations.test.ts` (17 cases, listed with grep: run).
Values above 0 are active, and events within one step merge. Consequence: `up == 0` draws nothing in Grafana.

### prometheus/prometheus v3.13.3 (Apache-2.0, read)

NOTICE.md already pins v3.13.3 for the PromQL parser. nixpkgs of flake.lock has 3.16.0 (read). The complete
diff of `rules/alerting.go` between both tags is only an added log helper (run).

- `ALERTS{alertname, alertstate, rule labels, alert labels}` = 1.
- `ALERTS_FOR_STATE` has no `alertstate`. Its value is `ActiveAt` in Unix seconds.
- Prometheus itself skips labels with `{{` when it looks up its own series (`QueryForStateSeries`). We use the same
  rule.
- Neither series is written until the state was restored after a restart, so a short gap after a restart is possible.
- `docs/querying/api.md`: `exclude_alerts` for rules, `limit` for series of a range query.

### Compose foundation, `DragGestureDetector.kt`, branch androidx-main (Apache-2.0, read)

Not the tag of our version. `detectDragGesturesAfterLongPress` calls onDragStart at the timeout and onDragEnd at lift,
also
without a movement. It has no slop after the long press, so a hold with a tremble also calls onDrag. We need an own
distance check with `viewConfiguration.touchSlop`. Verify against the Compose version of the catalog.

## B) Implementation with what exists

### Reused unchanged (read)

- `core/chart`: `math/Viewport.kt`, `draw/PlotFrame.kt` (`xOf`, `time`), `format/DashboardColor.kt`,
  `draw/SeverityMark.kt`, `time/TimeSheet.kt` (internal, needs a wider visibility or a public entry).
- `core/alerts` `LabelMatcher` with RE2/J, for regular expression against value.
- `core/query` PromQL parser, `ProxyRuleSource` of `data/prometheus`, `AuthenticatedHttp`.
- `core/auth` `UserIdentity.login`, for "own annotation". `userName()` gives the display name and is not usable for
  this.

### Reused with a change (read)

- `core/chart/panel/ChartGestures.kt`: already uses hold and drag for the cursor. This is the real conflict. Solution:
  hold and lift = sheet, hold and drag = cursor as today, then a button for a range.
- `ZoomableChart`, `PanelChart`: new parameters with empty defaults, because `feature:query` also uses `PanelChart`.
- `ChartCommand`, `ChartKeys`, `ChartShortcuts`: the new command. `Modifier.operatedBy` then makes it accessible.
- `draw/PlotLayout.kt`: a marker strip between plot and labels. `DescribeChart.kt`: the text alternative.
- `core/dashboard`: `Dashboard`, `DashboardSnapshot`, `PanelResults`, and the numeric panel ID, which `PanelKey` loses
  for repeated panels.
- `data/grafana` `DashboardParser` ignores `annotations.list` and `meta`. `DashboardAnswers` replaces the classic
  answer by `/apis/...` below schema version 39, and this one has no `meta`. Read the permissions before the
  replacement.
- `data/prometheus` `PrometheusApi` has no `query_range` yet. The smoke test proves that the proxy permits it.
- `core/query` selectors are internal. Add one public function that returns selectors for an expression. Macros such
  as `$__rate_interval` need the existing `numbersForVariables` before the parse.
- `docs/src/dashboards.md` says that the star is the only thing that the app changes in Grafana. This becomes wrong.

### New

Panel filter, sample-to-range calculation, matching rule, `ALERTS` reader, annotation API client, marker strip, three
sheets
(detail, form, switches), fakes.

### Modules and graph

No new module and no new edge in section 4.3. The contracts are in `core:dashboard`. `data:prometheus` already has
`core:query`, `feature:dashboards` already has `core:auth`. The architecture test fails for an unused edge, so none is
added in advance.

### Matching rule

The exact rule and its false positives and negatives are in section 5 of the draft. Notes from the test data (read, by
hand):

- `TargetDown` (`up == 0`) matches the `up` panels of `node-overview.json`. The later filter on labels removes the
  series of job `missing` from a panel with `job="node"`.
- `AlwaysFiring` (`vector(1)`) has no selector and never matches. This is the test for a false negative.

### Work packages

1. `core:dashboard` contracts, model, snapshot, panel filter, and `testing:fakes`. First, all others depend on it.
2. `data:grafana`: parser, permissions, API, Prometheus annotation query, `stackTest`. Parallel.
3. `core:query` matching and `data:prometheus` reader, `stackTest`. Parallel.
4. `core:chart`: strip, drawing, gesture, commands, images. Parallel.
5. `dev/stack`, `scripts/stack-accounts.sh`, `scripts/stack-test.sh`. Parallel, and needed by the suites of 2 and 3.
6. `feature:dashboards`, `docs/src/dashboards.md`, images. After 1 to 4.

Follow-up 4 (panel types) also changes `core:chart` and the dashboard parser. Do not run package 4 at the same time as
it.

### Test stack

- New `dev/stack/grafana/dashboards/annotations.json`.
- Annotations through `scripts/stack-accounts.sh` (it has an admin function `grafana <method> <path> [json]`). That
  Grafana has no file provisioning for annotations is assumed.
- New rule `Blinking`, for example `up{job="prometheus"} == 1 and on() (time() % 120 < 60)` with `for: 10s`. The
  expression is not run. The scrape and evaluation interval is 5 s, so a test must wait up to two minutes for a full
  cycle.
- `Blinking` also reaches Alertmanager. Tests that count all alerts, and the push tests, must be checked (assumed safe
  with severity `info`, not verified).
- `scripts/stack-test.sh` already checks `GET /api/annotations` for each role. Add POST per role and the `ALERTS`
  query.

## C) Risks

- **Gesture**: hold against drag and the haptics can be tested with Robolectric for logic only. The feel needs a
  phone.
- **Matching is a heuristic**. `up` and `node_cpu_seconds_total` are used for many purposes, so wrong alerts are
  likely there. Only the owner's real rules can show if it is good enough.
- **Accuracy**: start and end are exact to one step. Only the pending start is exact.
- **Remote rulers** (Mimir, Thanos) must write `ALERTS` back to the queried server. The test stack cannot prove this.
- **Limit of Grafana**: missing old annotations are only detected by "count equals limit".
- **Service accounts**: whether `login` is present and equal is assumed. If not, these profiles cannot edit.
- **Provisioned dashboards**: annotation permissions follow the dashboard scope, not `canSave`. Create on a
  provisioned dashboard is thus assumed to work. All dashboards of the test stack are provisioned, so the `stackTest`
  proves it.
- **Truncation by `limit`** of a range query: that the oldest Prometheus versions ignore the parameter is assumed.
- **Snapshot**: `SnapshotFormat` does not ignore unknown keys, so a downgrade of the app loses the offline copy
  (read).
- **Later Grafana**: the switch to the new annotation API would need a second client.
