# Research: dashboard variables (follow-up 5)

Marks: **run** = a command was run and its output seen. **read** = source read, not executed. **assumed** = not checked.
No build, test or query was run. A private Grafana and Prometheus were started for a few minutes and stopped before any
query was sent, because the brief excludes the test stack. So every statement about server behaviour is **read**.

## A) Reference sources

- `grafana/scenes`, tag v9.3.0, commit `bd4d688d`, Apache-2.0 (run: clone, licence file read).
  Path `packages/scenes/src/variables`. Grafana 13.4.0 pins this version in `package.json` (read).
  - Take: `interpolation/formatRegistry.ts`, field paths of `sceneInterpolator.ts`, `variants/MultiValueVariable.ts`,
    `variants/query/utils.ts`, `sets/SceneVariableSet.ts` (order), `macros/*`, `utils.ts` (filter text),
    `adhoc/*UrlSyncHandler.ts`, `components/getOptionSearcher.ts`.
  - Tests to port: `formatRegistry.test.ts` (191 lines), `sceneInterpolator.test.ts` (504), `query/utils.test.ts` (406),
    `MultiValueVariable.test.ts` (1006), `CustomVariable.test.ts` (444), `IntervalVariable.test.ts`,
    `DataSourceVariable.test.ts`, `SwitchVariable.test.ts`, `SceneVariableSet.test.tsx` (1084), `macros/*.test.ts`,
    `utils.test.ts`, `constants.test.ts`, `getOptionSearcher.test.ts`. From `AdHocFiltersVariable.test.tsx` (5146) only cases.
- `grafana/grafana` v13.4.0, commit `4382f47d`, AGPL-3.0-only, but Apache-2.0 for `packages/grafana-data`,
  `grafana-ui`, `grafana-runtime` (read).
  - Repeats: `public/app/features/dashboard-scene/scene/layout-default/{DashboardGridItem,RowRepeaterBehavior}.tsx` with tests.
  - Group-by: `serialization/groupByMigration.ts` with test.
  - Shared variables: `utils/predefinedVariables.ts`, `utils/crossDashboardVariablesSelection.ts` with tests.
  - Conditions: `conditional-rendering/conditions/*.tsx` with tests.
  - Schema v2: `apps/dashboard/kinds/v2/dashboard_spec.cue`. Examples in
    `apps/dashboard/pkg/migration/conversion/testdata/input`: `v2beta1.groupby-adhoc-vars.json`, `v1beta1.groupby.json`,
    `v1beta1.variable-conversions.json`, `v2beta1.tabs-and-rows-repeated.json`, `v1beta1.repeat-direction-default.json`.
  - The older engine (`public/app/features/variables`, `templating`) still has tests, for example
    `templating/template_srv.test.ts` (957 lines), but dashboards do not run on it.
- Prometheus plugin v13.2.5, commit `477c763f`, AGPL-3.0: `packages/grafana-prometheus/src/{metric_find_query,
variableMigration,add_label_to_query}.ts` with tests, `pkg/promlib/models/scope.go` with `scope_test.go`.
- Loki plugin 13.2.5, commit `e1c13be9`, AGPL-3.0: `src/LokiVariableSupport.ts`, `src/migrations/variableQueryMigrations.ts`,
  `src/datasource.ts` (`metricFindQuery`, `addAdHocFilters`, `getTagKeys`), `src/modifyQuery.ts`, with tests.

### Facts of Grafana 13.4 (read, except where marked)

- Types: query, adhoc, groupby, constant, datasource, interval, textbox, custom, switch, system, snapshot. Scopes are
  behind `scopeFilters`, experimental and off.
- `hide` has 4 values. 3 is `inControlsMenu`.
- `refresh` "never" still loads at the start: `SceneVariableSet.ts` only treats `onTimeRangeChanged` differently.
- `/api/dashboards/uid` returns the classic form. The smoke test asserts it for `dragoneye-v2` (test read, not run).
  `v2alpha1_to_v1.go` line 105 converts only `in.Variables` of the dashboard, so the `variables` of a row or tab
  (`RowsLayoutRowSpec`, `TabsLayoutTabSpec`) are lost. Tabs become rows, conditions have no classic form.
- `status.conversion.storedVersion` exists in the v1 resource (`dashboard_status_gen.go` line 17). That it is filled for a v2
  dashboard that is read as v1 is **assumed**.
- Shared variables: `/apis/dashboard.grafana.app/v2beta1/namespaces/<ns>/variables`, label `grafana.app/folder`, pages of 500. The switch `grafana.dashboardGlobalVariables` is GA and on. A dashboard opts in with the annotation
  `grafana.app/useCrossDashboardVariables` = `{"global": "all"|"none"|[names], "folder": ...}`. Without it nothing is
  injected. A failed read keeps the set that was there, so on the first load nothing is added.
- Group-by: the 13.4 web interface merges `groupby` into the `adhoc` variable of the same data source and drops it otherwise.
- **Group-by with the plugin of the stack**: plugin 13.2.5 sends `groupByKeys` only if `groupByVariable` or
  `dashboardUnifiedDrilldownControls` is on (`datasource.ts` line 446, and the same in the built files of the nix store, run:
  grep). Both have a `deletionTimestamp` of October 2026 in `toggles_gen.json` and are not in `registry.go`. So group-by has
  no effect there in the web interface, unless `grafana.ini` sets the switch (assumed). Plugin 13.3.2, which lies in the
  local state folder `.dev/stack`, sends it without a check (run: grep). The server part of 13.2.5 always applies the field
  (`query.go`, `ApplyFiltersAndGroupBy`).
- The server can also take `adhocFilters`. It keeps only the last filter per label, and the web interface does not use this
  path without scopes. The app thus adds filters itself.
- Loki: functions `label_names()` and `label_values([selector,] label)`, and the JSON types 0, 1 and detected field values.
  `label_names()` ignores a selector.
- Conditions: "equals" also matches when "All" is chosen and the value is `all`. An invalid regular expression gives true.

## B) Implementation with what exists

### Works today, with a test (read)

- Types query, custom, constant, interval with auto, text box, data source: `VariableParser.kt`, `VariableOptions.kt`,
  `VariableParserTest`.
- Order with parallel groups, cycle, double name: `VariableResolution.kt`, `VariableResolutionTest`.
- Regular expression, named groups, sort 0 to 8: `OptionFilter.kt`, `OptionOrder.kt`, `OptionRulesTest`, `GrafanaRegexTest`.
- 18 formats and `date` for the time: `ValueFormat.kt`, `Globals.kt`, `FormatVariableValueTest`, `DateFormatTest`.
- Repeats of panels and rows: `RepeatExpansion.kt`, `RepeatPositions.kt`, `RepeatTest`, `RepeatPositionTest`.
- `var-*`, `from`, `to` in dashboard links: `LinkAddresses.kt`, `LinkResolution.kt`, two `DashboardLinkTest`.
- Chips and sheets: `VariableChips.kt`, `VariableSheet.kt`.

### Defects against Grafana (read)

1. `label_names(x)` sends `x` as `match[]` and keeps `__name__`. Grafana uses `{__name__=~".*x.*"}` and removes it.
2. A query without a function runs as an instant query. Grafana reads `/api/v1/series`.
3. `hasTimeRefresh` is parsed and tested but no engine code reads it (run: grep). Each new time range loads all variables.
4. `html` escapes only `<` and `>`. Grafana also escapes `&`, `'` and `"`.
5. A value of a link that is not an option is dropped. Grafana keeps it at the first load. `allValue` in a link is not "All".

### Missing (read)

- Types switch, adhoc, groupby: `Variable.Unsupported`, a disabled chip.
- `hide` 1 and 3, `regexApplyTo`, static options, custom values, `description`, `skipUrlSync`, option fields, `${v["key"]}`.
- Custom options, constants and `allValue` with references. `__searchFilter`. Several data sources for one variable.
- `__user`, `__org`, `__namespace`, `__timezone`, `__theme`, `__url`, `__value`, `__data`, `__series`, `__field`.
- Panel links and data links: `PanelParser.kt` does not read `links`.
- Loki variables. `LabelQueries` has only Prometheus. What the app sends for a Loki variable was not checked.
- v2 form, tabs, section variables, conditions, shared variables.
- Kept choices: only memory and `SavedStateHandle` (`DashboardChoices`).
- `LivePanelReader` always uses an empty `VariableSelection`, so a stat widget ignores each choice.
- No time limit for a regular expression in `DashboardRegex.kt` (run: grep).

### Reuse

- Unchanged: `DashboardRegex`, `OptionOrder`, `DashboardStart`, `CalculationThreads`, `EncryptedStorage`,
  `ChoiceSheet`, `ScrollingChipRow`, `DashboardShortcut` (its ID is stored by Android).
- With a change: `Variable` (new types, common fields), `ValueFormat`, `Reference`, `Globals`, `Offer`, `OptionFilter`,
  `VariableQuery`, `VariableOffers`, `VariableResolution` (reload of a part), `RepeatExpansion`, `LinkResolution`,
  `DashboardAnswers`, `LivePanelReader`, `WidgetChoice.Stat` (new field with a default), `DashboardSnapshot` (defaults).
- Replaced: `LabelQueries` and `FakeLabelQueries` by `SourceVariables` and a fake with a contract test.
- New: v2 parser, `ChoiceStore`, filter code, conditions, tabs, filter sheets, "All variables" sheet, link menu.

### Modules

No new module. `core:query` uses `core:dashboard`, so the PromQL parser cannot be used from `core:dashboard`. A contract with one
implementation per data source type avoids a move of the grammar. New graph edge: `data:loki ──▶ core:dashboard`.
`data:prometheus ──▶ core:query` exists already.

### Work packages

1. Proof on the test stack: `storedVersion`, section variables in v2 only, `groupByKeys`, permission for shared variables. Owns
   `dev/stack/**`, `scripts/stack-test.sh`. First, alone.
2. Model and contracts: `core/dashboard/model/**`, `SourceVariables`, `ChoiceStore`, fakes. After 1, alone.
3. Interpolation and macros: `core/dashboard/interpolation/**`. Parallel with 4 to 7.
4. Order, options, repeats: `core/dashboard/variables/**`. Parallel.
5. v2 parser, conditions, shared variables, links of panels: `data/grafana/**`. Parallel.
6. PromQL filters and functions: `data/prometheus/**`. Parallel.
7. Storage: `core/device/**`. Parallel.
8. Loki: `data/loki/**`. After follow-up 1 and 2.
9. Screen: chips, sheets, filters, tabs, links: `feature/dashboards/**`. After 3 to 5.
10. Widget: `core/surface/**`, `surface/**`. After 4 and 7.
11. User documentation and images. Last.

### Test stack

Dashboards `variables.json`, `filters.json`, `repeats.json`, `sections-v2.json`, `loki-variables.json`, a second
Prometheus data source and two shared variables. The draft (section 15) has the content of each. Today's dashboards cover
query, custom, datasource, interval, constant, text box, one chain, one panel repeat and one simple v2 dashboard.

## C) Risks

- The v2 form doubles the parser work and grows with Grafana. It is the largest part. Tabs also change the screen.
- `v2beta1` of the shared variables can disappear in a later Grafana. A failed read is not fatal.
- Follow-up 1 (Loki) creates `data:loki`. Work package 8 waits for it.
- Follow-up 6 (offline) reads the snapshot format. The field defaults must be agreed with it.
- The widget file is not encrypted, so a chosen value is in clear text there.
- The app always escapes `"` in PromQL. The web interface does not by default, so an odd query can differ.
- Not provable without a device: scroll and memory with tabs and 100 copies, the filter sheet with a keyboard, TalkBack order.
- Not provable without another server: Grafana older than 13, and behaviour with the switches of an operator.
