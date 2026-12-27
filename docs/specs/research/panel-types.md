# Panel types: research report

Follow-up 4. The draft specification is `panel-types.md` in the same directory.

Marks: **[run]** a command gave this result (only file listings and counts, no program of the project was started),
**[read]** read in source or documentation, **[assumed]** not verified.

## 0. Main findings

1. Grafana 13.4.0 has 28 core panels. The app draws 7, two others (`logs`, `logstable`) relate to follow-up 1. [run, read]
2. The app applies no transformation, it only shows a notice (`Panel.hasTransformations`). The transformations are about
   7,500 lines of source and 17,000 lines of tests upstream. No single panel except geomap (8,780) and canvas (7,460 plus
   5,900 in `features/canvas`) is as large, and most of these two is the editor. [read, counts run]
3. The app shows wrong values today: a target with `format: heatmap` arrives as cumulative buckets, and Grafana
   subtracts them in the browser (`result_transformer.ts`). The app does not, so a bar gauge, table, stat or time series
   with this format shows cumulative counts. This can be corrected before the follow-up. [read, not run]
4. The app sends only targets with a non-blank `expression`, unless a server expression exists (`Panel.sentTargets`).
   Queries of TestData, SQL and others are not sent. [read]
5. The data source `-- Dashboard --` has no handling, so such a panel has no data. [read]
6. Field overrides with matchers other than name, regular expression, type and refId have no effect. [read]
7. The base map can come from Grafana itself: the package has `public/maps/countries.geojson` (256 KB) and
   `public/gazetteer/*`. No tile server is needed. [run, listing of the package. The HTTP answer is assumed]
8. TestData is in the Grafana package of the test stack. `raw_frame`, `node_graph`, `flame_graph` and `trace` have no
   handler in its backend, so the app cannot get them. `csv_content` can give the same columns. [read]

## A. Reference sources

| Source                                | Path                                                                              | Licence                       | Taken                                                  |
| ------------------------------------- | --------------------------------------------------------------------------------- | ----------------------------- | ------------------------------------------------------ |
| grafana/grafana v13.4.0 (4382f47d)    | `packages/grafana-data/src/transformations/`                                      | Apache-2.0                    | Transformations, matchers, reducers, tests             |
| same                                  | `packages/grafana-data/src/field/`                                                | Apache-2.0                    | Order of field settings, colour modes                  |
| same                                  | `packages/grafana-data/src/utils/nodeGraph.ts`                                    | Apache-2.0                    | Field names of node graph frames                       |
| same                                  | `public/app/features/transformers/`                                               | AGPL-3.0-only                 | Heatmap calculation and the other transformations      |
| same                                  | `public/app/plugins/panel/<id>/`                                                  | AGPL-3.0-only                 | Options, preparation of data, tests                    |
| same                                  | `public/app/core/components/TimelineChart/`                                       | AGPL-3.0-only                 | Timeline (partly ported already)                       |
| same                                  | `public/app/features/{geo,dimensions,canvas}/`                                    | AGPL-3.0-only                 | Locations, geohash, gazetteer, dimensions, constraints |
| same                                  | `public/app/features/explore/TraceView/`                                          | AGPL, `components` Apache-2.0 | Span tree                                              |
| same                                  | `packages/grafana-flamegraph/`                                                    | see below                     | Levels, collapse, colours, tests                       |
| grafana-prometheus-datasource v13.2.5 | `packages/grafana-prometheus/src/result_transformer.ts`, `pkg/promlib/converter/` | AGPL-3.0                      | Classic buckets, fixtures of native histograms         |
| uPlot 1.6.32                          | as in NOTICE.md                                                                   | MIT                           | Bars, scales                                           |
| Prometheus 3.16.0                     | configuration documentation                                                       | Apache-2.0                    | Scrape settings only                                   |

- `packages/grafana-flamegraph/package.json` says Apache-2.0, but `LICENSING.md` does not list the directory. The draft
  treats it as AGPL-3.0, which is the safe reading. [read]
- The data source repository is not Grafana's main repository. Section 9.5 permits "Grafana and uPlot". Confirm that
  this includes the repository, or name it there. [read]
- Not ported: d3-force (ISC), @msagl/core (MIT, very large), d3-scale-chromatic (ISC), ml-regression (MIT),
  OpenLayers (BSD-2), MapLibre. Each needs a change of section 9.5. [licences of msagl, ml-regression, OpenLayers and
  MapLibre assumed, the others read]

### A.1 Panels

Lines are source without tests, then test files. Paths are below `public/app/plugins/panel/`. All counts [run], options
[read], costs and risks are estimates.

| Panel                                          | Size              | Files that matter                                                                                     | Exists in the app                           | Cost      | Main risk                                 |
| ---------------------------------------------- | ----------------- | ----------------------------------------------------------------------------------------------------- | ------------------------------------------- | --------- | ----------------------------------------- |
| heatmap                                        | 3480/13           | `fields.ts`, `utils.ts`, `migrations.ts`, `features/transformers/calculateHeatmap/{heatmap,utils}.ts` | axes, cursor on time, layout                | large     | second cursor axis, speed of 40,000 cells |
| histogram                                      | 882/5             | `utils.ts`, `transformers/histogram.ts`                                                               | bars, stacking                              | medium    | native buckets with exponential limits    |
| state-timeline                                 | not counted       | `core/components/TimelineChart/{timeline,utils}.ts`, `state-timeline/hooks.tsx`                       | `DrawTimeline`, `TimelineRows`, `StateSpan` | small     | none                                      |
| status-history                                 | 409/2             | same, `TimelineMode.Samples`                                                                          | same                                        | small     | many samples on 360 dp                    |
| piechart                                       | 1143/3            | `PieChart.tsx`, `utils.ts`                                                                            | `ReducedValues`, legend                     | medium    | many slices                               |
| barchart                                       | 2348/11           | `utils.ts`, `bars.ts`, `distribute.ts`                                                                | `SeriesBars`, `Stacking`                    | large     | axis of categories, label space           |
| trend                                          | 242/3             | `utils.ts`                                                                                            | the time series chart                       | medium    | cost is the x axis, not the panel         |
| xychart                                        | 2304/11           | `utils.ts` (`prepSeries`), `scatter.ts`, `migrations.ts`                                              | axes                                        | large     | nearest point, two number axes            |
| candlestick                                    | 1027/5            | `fields.ts`, `utils.ts`                                                                               | time axis, bars                             | medium    | none                                      |
| alertlist                                      | 1598/3            | `util.ts`, `UnifiedAlertList.tsx`, `types.ts`                                                         | `RuleSource`, `Rule.Alerting`               | medium    | Grafana-managed rules are out of scope    |
| dashlist                                       | 632/4             | `DashList.tsx`, `utils.ts`                                                                            | `DashboardCatalog.search`, stars            | small     | recently viewed is browser data           |
| annolist                                       | 645/1             | `AnnoListPanel.tsx`                                                                                   | none, follow-up 3                           | small     | dependency                                |
| news                                           | 376/5             | `feed.ts`, `rss.ts`, `atom.ts`, `atom.xml`, `rss.xml`                                                 | none                                        | medium    | third-party host                          |
| logs                                           | 1007/3            | follow-up 1                                                                                           | none                                        | none here | none                                      |
| logstable                                      | 2532/19           | `fields`, `transforms`                                                                                | `CellTable`, follow-up 1                    | medium    | beta, hidden from the panel list          |
| canvas                                         | 7460/11           | `features/canvas/{elements,runtime}`, `features/dimensions`                                           | none                                        | large     | layout depends on the window size         |
| geomap                                         | 8780/40           | `layers/data/*`, `features/geo/{utils,format,gazetteer}`                                              | none                                        | large     | expectation of real map tiles             |
| nodeGraph                                      | 3633/8            | `utils.ts`, `layout.ts`                                                                               | none                                        | large     | own layout has crossing edges             |
| flamegraph                                     | 76/0 + package    | `FlameGraph/{dataTransform,rendering,treeTransforms,colors}.ts`                                       | none                                        | large     | no real source in the stack               |
| traces                                         | 172/1 + TraceView | `TraceView/utils/transform.ts`                                                                        | none                                        | medium    | no real source in the stack               |
| live                                           | 593/1             | alpha, WebSocket                                                                                      | none                                        | tile      | none                                      |
| debug                                          | 409/0             | alpha, browser events                                                                                 | none                                        | tile      | none                                      |
| timeseries, stat, gauge, bargauge, table, text |                   |                                                                                                       | drawn                                       | data      | see section B                             |

`text` in 13.4 also has `renderMode` once or per row with query data. The app does not have it. [read]

### A.2 Options that matter

- heatmap: `calculate`, `calculation.{xBuckets,yBuckets}{mode,value,scale}`, `color{mode,scheme,scale,exponent,steps,
reverse,min,max}`, `cellGap`, `cellValues`, `filterValues{le,ge}`, `rowsFrame{layout,yBucketScale}`, `showValue`,
  `yAxis{unit,decimals,min,max,reverse}`, `legend.show`. The defaults are Oranges, exponent 0.5, 64 steps, hide <= 1e-9.
- histogram: `bucketCount` 30, `bucketSize`, `bucketOffset`, `combine`, stacking, fill 80, line width 1.
- piechart: `pieType`, `displayLabels`, `legend.values`, `sort`, `reduceOptions`.
- barchart: `xField`, `orientation`, `stacking`, `showValue`, `groupWidth` 0.7, `barWidth` 0.97, `barRadius`,
  `colorByField`, `xTickLabelMaxLength`, `xTickLabelSpacing`. `xTickLabelRotation` and `fullHighlight` are not taken.
- state-timeline: `alignValue`, `mergeValues`, `perPage` 20, `rowHeight` 0.9, `showValue`. status-history: `colWidth` 0.9.
- trend: `xField`, one frame, rising values. xychart: `mapping`, `series[]` matchers, `pointSize{fixed,min,max}`,
  `pointShape`, `show`, `fillOpacity`, line style.
- candlestick: `mode`, `candleStyle`, `colorStrategy`, `colors`, `fields`, `includeAllFields`.
- alertlist: `maxItems`, `sortOrder`, `dashboardAlerts`, `groupMode`, `groupBy`, `alertName`, `stateFilter`,
  `alertInstanceLabelFilter`, `datasource`, `folder`, `viewMode`, `showInactiveAlerts`.
- dashlist: `showStarred`, `showSearch`, `showRecentlyViewed`, `showHeadings`, `showFolderNames`, `query`, `tags`,
  `folderUID`, `maxItems`, `includeVars`, `keepTime`. annolist: `limit`, `tags`, `onlyFromThisDashboard`,
  `onlyInTimeRange`, `navigateBefore`, `navigateAfter`, `navigateToPanel`. news: `feedUrl`, `showImage`.
- nodeGraph: `layoutAlgorithm`, `nodes{mainStatUnit,secondaryStatUnit,arcs}`, `edges`. The node limit is 200. [read]
- geomap: `view`, `basemap`, `layers[]{type,config,location,filterData}`, `tooltip`. canvas: `root.elements[]
{type,placement,constraint,background,border,config,connections}`, `panZoom`, `zoomToContent`.

### A.3 Transformations

Source lines / test lines. Apache-2.0, in `packages/grafana-data/src/transformations/transformers`: calculateField
823/1784, concat 105/137, convertFieldType 323/667, convertFrameType 66/45, ensureColumns 52/142, filter 120/39,
filterByName 70/239, filterByRefId 39/69, filterByValue 142/393, formatString 134/106, formatTime 76/110, groupBy
232/640, groupingToMatrix 168/363, groupToNestedTable 357/936, histogram 699/1102, joinByField 86/1243, joinDataFrames
668/967, labelsToFields 137/462, limit 58/152, merge 227/664, order 115/465, organize 54/167, reduce 282/696, rename
69/197, renameByRegex 65/243, seriesToRows 108/306, sortBy 63/170, transpose 116/293. Matchers about 700,
`fieldReducer.ts` 751.

AGPL-3.0, in `public/app/features/transformers`: calculateHeatmap 620/447, configFromQuery 123/415 plus
fieldToConfigMapping 409, extractFields 145/428 plus fieldExtractors 178, fieldLookup 83/377, joinByLabels 158/187,
partitionByValues 305/348, prepareTimeSeries 356/435, regression 154/251, rowsToFields 101/179, smoothing 267/744,
timeSeriesTable 312/296, spatial.

- `smoothing` is behind the feature toggle `smoothingTransformation`. `append` is a pass-through, because Grafana has no
  such transformer. [read]
- `spatial` needs OpenLayers geometry. It is the only one that is not planned for technical reasons. [read]
- An unknown transformation id is a pass-through in Grafana. The draft deliberately shows a notice instead. [read]

### A.4 Test fixtures of Grafana

- Unit fixtures: `flamegraph/src/FlameGraph/testData/{dataBasic,dataNestedSet}.ts`, `news/{atom,rss}.xml`, inline frames
  of the transformer tests, `converter/testdata/prom-matrix-histogram-no-labels*`, `prom-matrix-histogram-partitioned*`,
  `prom-vector-histogram-no-labels*`, `result_transformer.test.ts` lines 520 to 1317, six test files in `features/geo`.
- Dashboards in `devenv/dev-dashboards/`: `panel-heatmap/{heatmap-calculate-log,heatmap-legacy,heatmap-x}`,
  `panel-histogram/histogram_tests`, `panel-piechart/panel_test_piechart`, `panel-barchart/*`, `panel-timeline/*`,
  `panel-status-history/*`, `panel-trend/trend_example`, `panel-xychart/*`, `panel-candlestick/*`, `panel-canvas/*`,
  `panel-geomap/*`, `panel-flamegraph`, `panel-dashlist`, `transforms/*`. Most use `csv_content`, `csv_file` or
  `random_walk`. Those with `raw_frame` need a conversion to CSV. [read]
- Devenv is AGPL. A copied dashboard needs an entry in NOTICE.md. Own small dashboards avoid this, so take the CSV idea
  and not the files where possible.

## B. Implementation

### B.1 Reused without change

`PanelExecution`, `SnapshotStore`, `PanelFeed`, `FullScreenPanel`, `PanelNotice`, `PanelMessage`, `ValueMapping`,
`Thresholds`, `Stacking`, `LogAxis`, `SymmetricLogAxis`, `Legend`, `CellTable`, `DashboardCatalog`, `RuleSource`. [read]

### B.2 Reused with a change

| File or type                                                                                                   | Change                                                                 |
| -------------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- |
| `core:dashboard` `Frame`, `Field`, `Column`                                                                    | meta type, field settings, nested frames                               |
| `core:dashboard` `Panel.hasTransformations`, `sentTargets`                                                     | list of transformations, all targets                                   |
| `core:dashboard` `FieldRules`, `Calculation`, `FieldColor`                                                     | more matchers, four reducers, colour schemes                           |
| `core:dashboard` `PanelContent`                                                                                | sealed groups, new types                                               |
| `core:dashboard` `PanelRequests`                                                                               | variables with one value in queries of other data sources              |
| `data:grafana` `Frames`, `FrameJson`                                                                           | keep `meta.type` and the field settings, both are read and dropped now |
| `data:grafana` `QueryAnswerParser`, `LabelTable`                                                               | format `heatmap`                                                       |
| `data:grafana` `PanelContentParser`                                                                            | one parser file for each type. The `when` becomes a map                |
| `core:chart` `Viewport`, `CursorStops`, `ChartGestures`, `ChartCursor`, `ChartKeys`, `PlotFrame`               | horizontal axis with three forms, today x is a `Long` time             |
| `core:chart` `ChartColor`                                                                                      | variant `Ramp`                                                         |
| `PanelChart`, `DescribeChart`, `PanelFields.completedFor`, `LargePanelHeight`, `PanelResultView`, `PanelBands` | each has a `when` over all contents                                    |

### B.3 New

- `core:transform` (JVM): one file for each transformation, `TransformPipeline`, `HeatmapCells`, `HistogramBuckets`.
  A separate module, because about 7,500 upstream lines become an estimated 3,500 to 4,500 lines of Kotlin, more than
  `core:dashboard` has for all of its other tasks. AGPL and Apache ports stay in separate files.
- `core:diagram` (Android): the plane and the six diagram types. `core:chart` has 9,437 lines already. [run]
- `data:news` (JVM): `FeedReader` behind `NewsFeeds` in `core:dashboard`, with its own OkHttp client.
- Port `PanelListings` in `core:dashboard`, implemented by `data:grafana` and `data:prometheus`. No new edge from
  `core:dashboard` to `core:query`, which would be a cycle.

Graph lines for section 4.3 are in section 11 of the draft. The lists of `app` and `feature:dashboards` get the new names.

### B.4 Work packages

| Package                                               | Owns                                                 | After                                        | Parallel with                 |
| ----------------------------------------------------- | ---------------------------------------------------- | -------------------------------------------- | ----------------------------- |
| 1a frames and settings                                | `core:dashboard` model, `data:grafana` `Frames*`     | none                                         | none, it changes shared types |
| 1b Apache transformations                             | `core:transform/*` first half                        | 1a                                           | 1c, 1d, 1e                    |
| 1c AGPL transformations                               | `core:transform/*` second half                       | 1a                                           | 1b, 1d, 1e                    |
| 1d queries, `-- Dashboard --`, format heatmap         | `PanelRequests`, `TargetParser`, `QueryAnswerParser` | 1a                                           | 1b, 1c, 1e                    |
| 1e ramps, matchers, tile                              | `core:chart/theme`, `FieldMatchers`                  | 1a                                           | 1b, 1c, 1d                    |
| 1g horizontal axis                                    | `Viewport`, cursor, gestures                         | none                                         | 1b, 1c, 1d, 1f                |
| 1f test stack                                         | `dev/stack`, `nix/stack.nix`, `panel-data`           | none                                         | all                           |
| 2a heatmap                                            | `core:chart` heatmap files, parser file              | 1                                            | 2b, 2c                        |
| 2b histogram                                          | `core:chart` histogram files, parser file            | 1                                            | 2a, 2c                        |
| 2c timelines                                          | `Timeline*` files                                    | 1                                            | 2a, 2b                        |
| 3a pie, 3b bar chart, 3c table cells                  | own files                                            | 1                                            | each other                    |
| 4a trend, 4b XY chart, 4c candlestick                 | own files                                            | 1                                            | each other                    |
| 5a lists port and dashboard list                      | `PanelListings`, list panel                          | 1                                            | none                          |
| 5b alert list, 5c annotations, 5d news, 5e logs table | own files                                            | 5a, 5c also follow-up 3, 5e also follow-up 1 | each other                    |
| 6a plane, 6b static files of Grafana                  | `core:diagram`, `data:grafana`                       | 1                                            | each other                    |
| 6c node graph, 6d geomap, 6e canvas                   | own files                                            | 6a, 6b                                       | each other                    |
| 7a flame graph, 7b traces                             | own files                                            | 6a                                           | each other                    |

- The horizontal axis (1g) is in stage 1, because histogram, bar chart, trend and XY chart all need it. Without it there,
  the stages 2 to 4 could not change their order.
- Conflicts between packages occur in the `when` blocks and in `PanelContent`. The last commit of 1a therefore adds all
  new contents as empty types that show the tile.

### B.5 Relative cost

Stage 1 is the largest with about a third of the total. Then stage 6, stage 2, stage 3, stage 4, stage 7, stage 5.
[assumed, from the line counts]

### B.6 Test stack

- `dev/stack/prometheus.yml`: `scrape_native_histograms: true` and `always_scrape_classic_histograms: true` in the job
  of Prometheus. Both are false by default in 3.16.0. [read] The metric `prometheus_http_request_duration_seconds` then
  has both forms. [assumed]
- `datasources.yml`: a data source of the type `grafana-testdata-datasource`.
- Seven dashboards, one for each stage. The dashboard list of `GrafanaDashboardCatalogStackTest` line 31 names the
  existing ones and needs the new ones. The geomap panel "Unsupported panel" of `panel-options.json` must change its type.
- `Caddyfile`: a static feed on its own host name, with the certificate authority of the stack.
- A rule in `rules.yml` that fires always and one that is pending, if they do not exist, for the alert list.
- Panels that need no new server: all of them with `csv_content`. Real Pyroscope and Tempo are not added.

## C. Risks

1. **Size.** All stages together are larger than the present `core:chart`. Stage 1 has little to show, so it is easy to
   stop before it is complete. Its value is real, because each dashboard with a transformation is wrong today.
2. **Correct order of field settings.** A transformation can change types and names, and the overrides run after it. A
   mistake gives plausible but wrong values. Tests against recorded frames of Grafana reduce this.
3. **Canvas.** The dashboard does not store the size of the window, so constraints cannot be resolved exactly. [read]
4. **Geomap.** Users expect streets. Outlines are only useful for countries and regions. Tiles need a server, and:
   OpenStreetMap needs attribution and its own User-Agent, forbids offline use and can withdraw access. CARTO needs a key
   for each customer. [read]
5. **Other data sources.** Escaping of multi-value variables is code of each plugin. The draft refuses it and says so.
6. **News.** The first host outside of Grafana and the relay. Section 4 of the base specification needs an exception.
7. **Follow-ups.** Annotations list needs follow-up 3, logs table needs follow-up 1, the variables of follow-up 5 change
   the same interpolation code as package 1d.
8. **Base specification.** Tempo is excluded in section 2. The traces panel is therefore a display of a frame and no
   trace feature. Section 5.1 wants calm charts, and the Android design skill wants expressive elements. The specification
   wins.

Not provable without a device: speed of the heatmap and the plane, gestures in a scrolling dashboard, TalkBack, haptics,
contrast of dynamic colours on a real wallpaper. Not provable without another server: Pyroscope, Tempo, SQL and real
service graphs. Nothing here was run against the test stack.

Skills invoked: `technical-voice:technical-voice`, `mobile-design-skills:mobile-design-android`.
