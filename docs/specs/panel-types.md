# Panel types

The app draws the panel types of Grafana 13.4. The live panel and the debug panel have a tile with
the reason instead.

## 1. Decisions

- The scope is all 28 types in `public/app/plugins/panel/` of Grafana 13.4.0. Section 3 has the result for each type.
- External plugins are not supported. The panel shows a tile with the name of the plugin.
- The drawings use Compose `Canvas`, as in section 4.4 of the base specification. The app has no chart, map or graph
  library.
- Grafana decides what a value means and where it goes. The theme decides how it looks (section 9.5 of the base
  specification).
- No panel sends a request that writes. The buttons and the actions of a canvas panel do nothing.
- Canvas, geomap, node graph, traces and alert list are reduced. Sections 8, 9 and 10 say what is missing and why.
- The app talks to Grafana and the relay only. The one exception of a panel is the feed of a news panel (section 8).
- If the app leaves out a part that changes the meaning of a panel, the panel has a notice that names it.

## 2. Reference sources

- `grafana/grafana` 13.4.0, `packages/grafana-data` (Apache-2.0): The standard transformations, the matchers, the
  reducers and the colour modes.
- `grafana/grafana` 13.4.0, `packages/grafana-flamegraph` (Apache-2.0, as its `package.json` says): The levels, the
  colours and the function table of the flame graph.
- `grafana/grafana` 13.4.0, `public/app` (AGPL-3.0): The options of each panel in `panelcfg.gen.ts`, the preparation of
  its data, the timeline, the other transformations, the location and dimension code.
- `grafana/grafana-prometheus-datasource` 13.2.5 (AGPL-3.0): The heatmap format of classic histograms in
  `result_transformer.ts`, and the frames of native histograms in `pkg/promlib/converter`.
- `leeoniya/uPlot` 1.6.32 (MIT): Bars and scales.

Not ported: `d3-force`, `@msagl/core`, `d3-scale-chromatic`, `ml-regression`, OpenLayers and MapLibre. Section 9.5 of
the base specification permits a port from Grafana and uPlot only, and own code replaces the small part of these
libraries that the app needs.

## 3. Panel types

| Panel type (ID)                     | Section                   | Result  |
| ----------------------------------- | ------------------------- | ------- |
| Time series, stat, gauge, bar gauge | 4                         | drawn   |
| Table (`table`)                     | 6                         | drawn   |
| Text (`text`)                       | none                      | drawn   |
| Heatmap (`heatmap`)                 | 5                         | full    |
| Histogram (`histogram`)             | 5                         | full    |
| State timeline (`state-timeline`)   | 5                         | full    |
| Status history (`status-history`)   | 5                         | full    |
| Pie chart (`piechart`)              | 6                         | full    |
| Bar chart (`barchart`)              | 6                         | full    |
| Trend (`trend`)                     | 7                         | full    |
| XY chart (`xychart`)                | 7                         | full    |
| Candlestick (`candlestick`)         | 7                         | full    |
| Alert list (`alertlist`)            | 8                         | reduced |
| Dashboard list (`dashlist`)         | 8                         | full    |
| Annotations list (`annolist`)       | 8                         | full    |
| News (`news`)                       | 8                         | full    |
| Logs (`logs`)                       | [Loki logs](loki-logs.md) | full    |
| Logs table (`logstable`)            | 8                         | full    |
| Node graph (`nodeGraph`)            | 9                         | reduced |
| Geomap (`geomap`)                   | 9                         | reduced |
| Canvas (`canvas`)                   | 9                         | reduced |
| Flame graph (`flamegraph`)          | 10                        | full    |
| Traces (`traces`)                   | 10                        | reduced |
| Live (`live`), debug (`debug`)      | 4                         | tile    |

- "Full" means that each option which changes a value or its place works, except for the differences that the section of
  the type names. The mouse options of the tooltip, the gradients and the exemplars are left out in all types, and the
  documentation lists them.
- "Drawn" means a type of section 6.1 of the base specification. The sections here only have what the transformations,
  the axes and the new cells of a table add to it.

## 4. Data and axes

The tables, stats and charts show the same values as Grafana, also for a panel with transformations.

### Frames

- `Frame` has the type of its `meta` (`heatmap-cells`, `heatmap-rows` or none). `Field` has `options`, which are the
  settings that the data source or a transformation gives.
- The order of the settings is that of Grafana: the field, then the defaults of the panel, then the overrides.
- `Column` is a text, a number, a time, a boolean, or `Nested` for frames in a cell.
- A Prometheus query with the format `heatmap` gives cumulative buckets. The app sorts them by `le`, subtracts each
  bucket from the next one and joins them, as Grafana does. This applies to each panel type, for example also to a bar
  gauge.
- A native histogram arrives as a frame of the type `heatmap-cells` and needs no conversion.
- `core:dashboard` has the names of the fields, the matchers, the values of the cells and the reducers, because the
  transformations and the drawings both need them. The time shift `interval` of a field is not kept, because no part
  uses it.

### Transformations

- They run in the app after the answer of a panel and before the colours and the names. Section 11 has the module.
- Each has its options, its frame filter and its variables. A disabled one does not run.
- The model keeps the options as JSON. Each step of `core:transform` reads its own options, so a new transformation
  changes only its own files and one line in the list of its folder. `standard` has the code of `@grafana/data`
  (Apache-2.0) and `feature` the code of `public/app` (AGPL-3.0).
- `core:transform` implements the port `PanelTransformer` of `core:dashboard`. A snapshot keeps the result of the
  transformations, so a dashboard without a connection needs no second run.
- Fields and frames: `organize`, `order`, `rename`, `renameByRegex`, `filterFieldsByName`, `filterFields`,
  `filterFrames`, `filterByRefId`, `ensureColumns`, `convertFrameType`, `noop`, `append`.
- Rows: `filterByValue`, `sortBy`, `limit`, `merge`, `concatenate`, `joinByField`, `joinByLabels`, `seriesToColumns`,
  `seriesToRows`, `transpose`, `rowsToFields`, `partitionByValues`, `prepareTimeSeries`, `labelsToFields`.
- Values: `reduce`, `groupBy`, `groupingToMatrix`, `calculateField`, `convertFieldType`, `formatTime`, `formatString`,
  `extractFields`, `configFromData`, `histogram`, `heatmap`, `regression`.
- Cells: `timeSeriesTable`, `groupToNestedTable`.
- `fieldLookup` finds the places of a geomap. Its table of places is a file of Grafana, and an error names a table that
  did not load. The column with the shapes of the places is left out.
- `spatial` is not supported, because it needs the geometry code of OpenLayers. `smoothing` is not supported, because
  Grafana 13.4 has it behind a feature toggle.
- If a panel has a transformation that the app does not support, the panel shows the data without any of its
  transformations and a notice that names the transformation. The result of a half pipeline could look correct.
- A transformation that fails gives an error. So does one that gives more than 200,000 rows, 5,000 columns or 5,000,000
  cells, because of the memory. A step checks its size before it builds the result.
- Different from Grafana: A time without a year or relative to now has no value. The names of months are English. A
  calculation with a missing value gives no number. The templates know the units none, string and percent, and another
  unit is an error. The sum of a text field has no value. `convertFrameType` to exemplars removes the frame.

### Queries

- A panel with the data source `-- Dashboard --` gets the answer of the panel that it names, and also its
  transformations if `withTransforms` is set. The other panel can itself use such a source. A panel that names itself
  through another one shows an error, and so does one that names a panel which does not exist. `adHocFiltersEnabled` is
  not supported.
- Equal requests of one refresh are sent one time. A source that is not on the screen gets the width of 500 pixels.
- A panel type without a result, such as text, sends no query.
- A query of another data source is sent to `/api/ds/query` as the dashboard has it. Without this, flame graphs and
  traces have almost no data. The app replaces the variables and `$__interval`. Such a panel has no minimum interval of
  Prometheus.
- A variable with a format, such as `${host:csv}`, is replaced for any number of values. The app cannot know how another
  data source escapes several values without a format, so the panel then shows an error that names the variable.
- Some queries run only in the frontend of a plugin, for example _Raw Frames_ of TestData. Such a panel shows an error
  or no data.

### Field settings

- The matchers of an override have the types of Grafana, for example `byTypes`, `byValue`, `numeric`, `time`, `first`
  and `firstTimeField`. The combinations `anyMatch`, `allMatch` and `invertMatch` are left out, because Grafana 13.4 has
  them for frames and values and not for fields.
- The reducers include `allIsZero`, `allIsNull`, `allValues` and `uniqueValues`. The last two give several values, which
  a panel shows with commas between them.
- The continuous colour modes give each value a place between the minimum and the maximum of its field. A colour ramp of
  the theme draws it.
- `ColorRamp` has three forms: one hue, two hues with a rising lightness, and two hues that meet in a neutral middle.
  The name of the scheme chooses the form and the hues. The ramps are not the colour schemes of D3, so similar schemes
  can look alike. The lightness changes in one direction, or away from the middle, so the order is visible without
  colour. A ramp ends with a contrast of at least 3:1.
- The low end of a ramp with a middle is fainter than the high end, so both ends are different without their hue.
- An area has the colour of the ramp. A mark gets a contrast of at least 3:1 and a text of at least 4.5:1, because the
  low end of a ramp is close to the background.

### Horizontal axis and tile

- The time axis is one form of a horizontal axis. The others are a number axis (linear, logarithmic) and an axis of
  categories. The cursor, the gestures and the layout work for each form.
- A place on each axis is a whole number: milliseconds for the time, and steps of the axis for numbers and categories. A
  chart implements `ViewAxis` and needs no gesture code of its own.
- The gesture has the window of the chart while a finger moves. `ChartGrip` keeps the place that the finger touched, and
  each window comes from this place and not from the last window. The place thus stays below the finger, also after a
  movement beyond the end of the data and back. The distance until Android recognizes a drag is part of the movement.
- A caller gets each window and gives it back later, for example from a `StateFlow`. Several movements can happen before
  that. `UnansweredWindows` thus has the windows that did not come back yet, and an old one does not move the chart back.
  A window that the chart did not send always counts, for example after a reset.
- The model for a new window can need more than one frame. Until then, `Modifier.movedTo` moves and stretches the last
  drawing to the current window. The axis labels and the data move together. A part that was not visible before stays
  empty until the model is ready.
- A number axis and a category axis have no "last value". Without a cursor, the legend then shows the names only.
- The tile of a panel that the app cannot draw has the name of the type and one reason: an external plugin, a type
  without use on a phone, a missing library panel, options of an old Grafana version, an unknown calculation, log lines
  that are not from Loki, a profile without Loki, or a type that this version of the app does not have. In full screen,
  a button opens the panel in the browser. A card of the dashboard has no button, because a tap on it opens full screen.
- No calculation over the values of a result runs on the main thread. `rememberCalculated` in `core:chart` does each of
  them on `CalculationThreads`: the fields, the model, the legend, the description, and the lines and blocks of a plot.
  Until the first result, the panel shows that it calculates. The indicator appears after 200 ms, so a small result does
  not flash. During the next calculation, the last result stays. Only one calculation runs at a time, and the next one
  is for the newest inputs. A preview and a reference image have one frame only, so they get the result at once.
- `CalculationThreadTest` counts the values that the main thread reads, for each type with a drawing, also when a second
  result has the same values. A new type that is not in its list fails the test. `DiagramThreadTest` in `core:diagram`
  is the same for the diagrams, because `core:chart` does not know them. Both use `ResultReads` of `testing:screens`.
- `PanelState.Ready` and `PanelField` are equal only to themselves, because a comparison of two results would read all
  of their values on the main thread.
- A drawing makes no object for each frame. The strokes, brushes, paths and measured texts are made with the layout or
  in `drawWithCache`. The detekt rule `AllocationInDraw` refuses the others. A gradient has one brush for each number of
  thresholds that the value can pass, so the animation of a gauge only selects one.
- The limit of "All values" is not for a calculation. A stat, a gauge, a bar gauge and a pie chart then have one value
  for each series, as in Grafana. The first three compose only the values in view, and the size of their text follows
  from the 50 longest values.
- `live` needs the WebSocket of Grafana Live, and `debug` shows the render events of the browser. Both are alpha types
  that Grafana hides by default, so they have a tile.

## 5. Distributions and states

### Heatmap

- Sources: buckets that Grafana calculates from series (`calculate`), classic buckets (`heatmap-rows`), and native
  histograms (`heatmap-cells` with `yMin` and `yMax`).
- Options: size or number of the buckets on both axes, linear, logarithmic and symmetric logarithmic y scale, tick
  position (`le`, `ge`, middle), unit, decimals, minimum, maximum and reversed y axis, colour mode (scheme, opacity)
  with steps, exponent, limits and reverse, hidden values (`filterValues`), cell gap, legend. Grafana 13.4 does not draw
  values in cells, so the app does not.
- Of several native histograms, the app draws the first one, as Grafana does, and a notice names the rest.
- The query asks for at most one column per 4 dp. A phone thus gets wider buckets of time and not thinner columns.
- The cells are in a bitmap with one pixel for the width of a column and the height of the plot in pixels. Each column
  is then drawn at its time without a filter, so dense cells and native cells with different heights use the same code.
- The cursor of the time series gets a second axis. A touch selects a cell. The rows below the chart show the time, the
  limits of the bucket and the count. Zoom stays on the time axis.
- The colour legend is a bar with its lowest and highest value, and a mark at the selected cell.
- Description: "Heatmap, 24 buckets from 1 ms to 10 s, most values in 5 ms – 10 ms, 14:20." The cursor actions read
  one column at a time.

### Histogram

- Sources: raw values, a frame with `xMin`, `xMax` and counts, `heatmap-rows` and `heatmap-cells`.
- Options: number, size and offset of the buckets, combined series, stacking (normal, percent), fill, line width,
  legend with calculations. The calculations of the legend use the raw values.
- A touch selects a bucket and shows its limits and counts. Description: the total, the range, and the fullest bucket of
  each series.

### State timeline and status history

- Both use `StateTimelinePanel`. Status history draws one block for each sample, with the options `colWidth`,
  `rowHeight`, `showValue` and legend. The colours come from the thresholds, the mappings or a continuous mode.
- Status history asks for at most one column per 8 dp. If it still gets more than one sample per 2 dp, it shows the
  message of Grafana that the query returns too many points.
- The state timeline also has the line width and the fill opacity. `perPage` works for both. A dashboard shows the rows
  of the first page that fit and the number of all others. Full screen has no pages and scrolls the rows.

### Details of the distributions and states

- The width in a `DashboardView` is a number of samples: one for each pixel, or one for each column of a panel with
  `leastColumnWidth`. The query then asks for at most this number, also if the dashboard permits more.
- The time axis of a status history has half a step more on each side, so the first and the last block are complete.
  The step is the shortest distance between two samples of one series. A single sample gets a tenth of the time.
- With more samples than one per 2 dp, the message replaces the chart. In full screen, the message keeps the gestures,
  so the user can zoom in until the blocks fit. Above 1,000 samples in a row, the app does not calculate the blocks.
- A state timeline uses a second time field as the end of each state, and applies `spanNulls` and `insertNulls`, as
  Grafana does. A state without a length keeps 1 ms.
- Blocks that are too narrow for a mark have one mark for each run of the same state, in the middle of the run. OK has
  none. If two marks would touch, the worse state keeps its mark. Full screen always has the legend of the states.
- The dashboard draws the first page, but the colours, the legend and the TalkBack text come from all rows.
- A histogram uses the model of the time series with one place for each bucket, so stacking, colours and legend are the
  same. A bar goes to the real end of its bucket, and a frame of the height of the plot marks the bucket at the cursor.
- The count axis of a histogram has the same range in each zoom, so the bars stay comparable. A bucket without values
  shows 0 at the cursor, and the space between two buckets shows a dash.
- A histogram has at most 2,000 buckets. With more of them, a message replaces the chart.
- `core:chart` uses `core:transform`, because the panels count the same buckets as the transformations.
- A heatmap has at most 2,000 columns, because a column of more would be thinner than a pixel. With more of them, a
  message replaces the chart.
- The width of a column is the shortest distance between two times. A single column gets a tenth of the visible time.
- Without a cursor, and after a step with the keys, a heatmap shows the fullest cell of the column. A step knows only
  the time, and TalkBack reads one cell for each column.
- The gap between two cells is at most a quarter of a cell, and a cell has at least one pixel.
- The low counts of a heatmap have less contrast than 3:1, because a gradient needs both ends. The count of each cell is
  in the rows below the chart. The highest count has the full contrast.
- The palest cell of a heatmap has a contrast of at least 1.5:1 to a card and to the full screen. This is close to the
  1.55:1 of a grid line on a light card, so a cell is as visible as the grid. The ramps of the theme start at 1.21:1
  there. A palette thus leaves out the first part of its ramp or of its opacities until all steps have the ratio.
- Another thread always fills the bitmap of a heatmap, because its size is that of the plot and not that of the data.
  The axes and a loading indicator are visible until the first bitmap exists. After a zoom, the last bitmap stays
  together with its columns until the next one is ready. A preview or an image test has only one picture, so
  `LocalInspectionMode` fills the bitmap at once.
- The count of a bucket in a histogram and of a cell in a heatmap has the data links of its field in full screen. In a
  histogram, the row of a link has the limits `xMin` and `xMax` and the counts of all series, and no time. In a heatmap,
  it is the row of the result with the time and all buckets.
- Only a heatmap of classic buckets has links, as in Grafana. A cell that the app calculates, or that comes from a
  native histogram, is no value of a field in the result.
- A variable can be the size or the number of the buckets of a heatmap, so `RepeatExpansion` resolves it.
- The options of a heatmap from Grafana 8 or before are converted, as the web frontend does.

### Differences from Grafana

- A heatmap has no exemplars, no histogram in the tooltip and no label or width of the vertical axis.
- The colours of a heatmap come from the theme. The scheme only gives the hues, and an unknown scheme is _Spectral_.
- Cells without two limits end where the next bucket starts. Grafana gives all of them the size of the first one.
- The axis of a linear heatmap ends at the limits of the buckets. A heatmap without a count above zero has its axes.
- In the opacity mode, the app ignores _Reverse_, as Grafana does, and draws the legend with the same opacity.
- The lowest opacity is not zero as in Grafana, because such a cell would look like an empty one.
- A block without a line is never paler than a contrast of 3:1, also if the fill opacity is lower.
- The legend shows the ranges of the thresholds only for numbers without value mappings. Otherwise it shows the states
  that occur.
- Grafana cannot zoom the axis of a histogram, but the app can.
- Grafana 13.4 draws no thresholds in a histogram, so the app draws none.
- The counts of a histogram never have the unit of the values. Grafana shows it if the query returns buckets.
- An offset does not cut the first bucket of a histogram, and a single bucket fills the axis.
- Growing buckets of a histogram with a limit of zero, below zero or without an end have the same width.
- A histogram ignores the label, the placement, the scale and the soft limits of the count axis.
- Grafana 13.4 has no label for an axis of a state timeline or a status history, so the app has none. The app hides the
  names if the axis has the placement _Hidden_, and ignores the width of the axis.

## 6. Categories

### Pie chart

- Options: pie or donut, calculation or all values with a limit, labels (name, value, percent), sort order, legend with
  value and percent, hidden fields, unit and decimals. A percent uses the sum of the visible slices.
- A phone has no space for a legend at the side, so it is below the chart as a list with a mark, the name and the
  values. A window that is wide enough has it at the side.
- A label is drawn only inside its slice and only if it fits. The legend has every value, so nothing is lost.
- A touch on a slice or on its row in the legend highlights both. The centre of a donut shows the selected value.
- A negative value has no slice. A notice names it, because a negative share has no meaning.
- Description: each slice with its name, value and percent, the largest first. After 10 slices it says how many remain.

### Bar chart

- Options: x field (text or time), orientation, stacking, group width, bar width, radius, values on bars, colour by
  another field, thresholds, line and fill, length and spacing of the labels, axis options, legend with calculations.
- `distribute.ts` is ported, so the bars have the places of Grafana. A touch selects a group. The description reads each
  category with its values.
- The automatic orientation of Grafana compares the width with the height. The app also uses horizontal bars if the
  labels do not fit below vertical ones.
- A bar has a thickness of at least 16 dp, and a group a touch height of 48 dp. If not all groups fit, a dashboard shows
  the first ones and "12 more". Full screen scrolls all of them. The angle of the labels is ignored.

### Table cells

- A sparkline cell shows the result of `timeSeriesTable`. A row with nested frames opens a sheet with its own table.

### Details of the categories

Pie chart:

- The legend is always a list. A row has the value or the percent if the legend or the labels ask for it, because a
  label that does not fit would otherwise be lost. Full screen always has the list with both.
- A selection stays until the user ends it. The title of the list says it, so a pie without a hole has it too.
- A percent leaves out the values below zero. Grafana puts them into the sum, so its percents can be above 100.
- A hidden field is not in the legend. Grafana keeps it there in grey, because its legend is a switch.
- A dashboard can ask for any number of slices. The app stops at 1000, because more are thinner than a pixel. A notice
  has the number of the values that are missing.
- The slices have the radius of Grafana without its margin of 16 pixels, but with space for the slice that grows. Their
  corners are not round, and the gap has the same width everywhere.
- The colour mode `gradient` is ignored. The row of the selected slice has a button for its links.
- `DisplayText` has the number of its value, as `DisplayValue.numeric` in Grafana.
- The limit only applies to _All values_. With a calculation, each series has a slice up to the 1000 of the app.
- A slice with the colour of a threshold has the mark of its state, because the colour alone does not say it. The mark
  needs a part of the slice in which it fits.

Bar chart:

- A stack has its own height above and below zero for each value. Grafana puts a whole series on one side by the sign of
  its sum, so a series with both signs has bars that lie over each other.
- The rows of a horizontal chart scroll as a list, and a tap on a row selects it. The bars that go up use `ViewAxis`, so
  they move and zoom as a time series does.
- Bars for times always go up. If not all of them fit, the last ones are shown, because they matter now.
- A chart has at most 10,000 categories. Nobody scrolls over more of them.
- The labels of bars that go up have no angle. The app uses rows instead, and cuts a long name in its middle.
- The label of a time has the steps of Grafana for a bar chart, which are not the ones of a time series.
- A value is not drawn if it does not fit. The cursor list in full screen has all of them.
- A part below the rows belongs to the shapes of the threshold lines, because they would hide a value.
- The legend has the steps of the thresholds, but not the items of value mappings.
- The colour of the palette by value, and the gradients are ignored.
- A bar with the colour of a threshold has the mark of its state at zero, or after its end if the bar is too short.
- The x field can hide its axis and give it a label. Its other placements are ignored, because the names are always
  below the bars or at their left side.
- Several frames become one by their first time field. If all of them have the same times, each row is a category, and
  otherwise a repeated time has its last row. Both are as in Grafana, but a row without a time has no category.

Table cells:

- The cell types include the sparkline and the data links. The types of section 12 show their value as text, and an
  action does nothing (section 14). A link is also available on a value with another cell type.
- A tap on a row in full screen opens a sheet with all values, a larger line, the links and the nested table. In Grafana
  a tap on a value follows its link, but a row of a phone is too narrow to hit one value among several.
- Every address from a cell or a text panel goes through `addressOpener()` of `core:ui`, so the app shows its host and
  asks before it opens. Only a web page can open, and a link to anything else has a disabled button with the reason. A
  dashboard of the same Grafana opens in the app.
- A path becomes an address of the Grafana server only after the values of the row are in it, because a value can be the
  start of the address.
- The variables of the dashboard are put into a link with the titles of the panels, so a snapshot has them. The
  references to a value and its row are filled when the cell is drawn.
- `Frame.value` is the number of a series in a cell, as `DataFrameWithValue` in Grafana. Sort and colour use it.
- A sort treats a missing number as the lowest one, a missing text as an empty one and a series without a number as
  zero. A column that is hidden can still colour the row. All of this is as in Grafana.
- The footer of a gauge is on the right side, below its numbers. Grafana puts it on the left side if the column is
  aligned to the right, but the numbers of its gauge stay on the right.
- The field of the nested tables is found by its name `__nestedFrames`, because `Frame` has no `custom` options. It is
  the first column. The sheet always shows the header of its table, so `showSubframeHeaders` has no use.
- The line has no options. The draw style, the width, the fill, the interpolation and the time range selection are
  ignored. All lines of a table have the time range of the panel.
- The texts of a cell are only calculated when the cell is drawn. The sort, the footers and the widths of the columns
  belong to the calculated model, and a large result leaves the main thread for them. With more than 25 columns, only
  the ones in view are composed. A column after the 200th has a fixed width, because each measurement of a text takes
  time.
- A row in full screen has a height of at least 48 dp, because it is a button. A dashboard keeps the height of Grafana.
- A screen reader says a row at once, with the name of the column before each of the first 10 values.

### Order and filters of a table

Both exist only in full screen, for the table and the logs table. `TableControl` of `core:chart` has the choices, and
the screen owns it, because its bar has the button.

- A tap on a title sorts in ascending order, the next one in descending order, and the third one goes back to the order
  of the panel. Only one column has an order of the user. The order of the panel can have several. The comparison is the
  one of the panel, by the type of the value. A title means the column that shows it, also if another column had this name
  in the result.
- If the panel has an order of its own, its columns show the arrow too. The first tap on such a column still sorts in
  ascending order, because the panel can have several columns in its order.
- The sheet of the filters has a search over all visible columns, and a row for each column with the option
  `filterable`. The option can be in the defaults and in an override. If no column has it, the sheet only has the search.
- A filter compares the shown text of a value, as Grafana does. A row must have one of the chosen texts of each filtered
  column. An empty value has the entry _Empty_. The search needs each of its words in some column of the row.
- The order of the steps is filter, sort, footers. So a footer only counts the rows that are left. It reads them in the
  order of the result, because a calculation such as _Last_ must not change with a tap.
- If a refresh removes a column, its filter has no effect and the order of the panel applies. The choices are still
  there when the column comes back. A chosen value that is not in the result any more can still be turned off.
- Another frame of the same panel starts without choices, because its columns have nothing to do with the ones before.
- The choices are in the saved state of the screen. They stay after a refresh, a rotation and a change of the time range.
  They end when the panel closes, and a dashboard never shows them.
- The calculation belongs to the model of the table, so it leaves the main thread. The old rows stay until the new ones
  are there. Another order starts at the first row.
- If no row is left, the panel says so and has a button that removes the search and the filters, but not the order.
- The filter button is an icon in the bar if the bar has at most one other icon. Otherwise it is an entry of the menu.
- TalkBack says the direction with the title of a column, and the action has the name _Change the order_. A table without
  a header cannot be sorted by the user, and neither can the column with the nested tables or the table in a sheet.
- Different from Grafana: the filter has no operators such as _Contains_ or _>_, and there is no order by more than one
  column with the shift key.

### Image and CSV of a panel

_Share_ in the menu of a panel in full screen makes a file and opens the share sheet of Android. `core:chart` draws the
panel, so the types that it draws from a result can be shared. Texts, lists, logs, diagrams and traces
cannot. A table and a logs table have two entries, _Share as image_ and _Share as CSV_.

Image:

- It has the title, the period, the time zone, the time of the data and the panel, in the theme of the app. If a filter
  of the dashboard has no effect on the panel, the image says so, as the tile does.
- The panel is drawn a second time outside the screen and recorded with a `GraphicsLayer`. The image is thus complete and
  not only the visible part. A panel asks for the space that it needs through `PictureNeeds`, for example for all
  columns of a table. A legend has all entries with their full names, also those that the user turned off on the screen.
- An image has at least 480 × 320 dp and at most 1600 × 3000 dp, with 2.5 pixels for each dp. The area has a limit too, so
  no side has more than 8192 pixels and the bitmap fits into the memory of a phone. If something does not fit, the last
  line of the image says that it has only a part of the data. The CSV file has all rows.
- The image has no selection, no cursor and no link. It has the period that is visible after a zoom.

CSV:

- The file follows RFC 4180: a comma between the values, CRLF after each line, and quotes around a value that needs them.
  It is UTF-8 with a byte order mark, because Excel would otherwise read an umlaut in a wrong way.
- It has all rows and columns of the table in the visible order, after the order and the filters of the user. Hidden
  columns, the footers and a column with nested tables are not in it.
- A number is the raw value with a point and without a unit, so a spreadsheet can calculate with it. A time is ISO 8601
  with the offset of the time zone of the panel. A value mapping replaces a time or a text, but not a number.
- A text that starts with `=`, `+`, `-`, `@`, a tab, a line break or the wide form of one of these signs gets an
  apostrophe before it, because a spreadsheet would run it as a formula. This also applies to a title. A plain number such
  as `-3.5` stays a number, also if the result has it as text.
- A cell with a link has only its text, because the address is not visible on the screen.

### Space on a phone

Number cards:

- `PanelBands` in `feature:dashboards` decides from the options of a panel, before the query, if it is a number card: a
  stat panel with at most one query, without "All values", and without a name together with a percent change. All other
  stat panels keep the full width and at least 4 units of height.
- A row with only number cards has 3 units of height, also in two columns.
- One query can still return several values. The card then lists them with their names and ends with the number of the
  ones that have no space. It has the colour and the mark of the worst value.
- A long value first gets a smaller style, and then a second line. The name is above the number and the percent change
  below it. The sparkline is at the bottom of the card, below the number.
- "No data" is at the place of the number, without a mark. An error is a mark and its title in one line.
- A notice, for example the age of the data after a failed refresh, is only a mark in the line of the title. TalkBack
  reads its text, and the full-screen panel shows it.

Bar gauges and tables:

- A bar gauge has at least 7 units of height in one or two columns, which is the space for four bars with their names.
  With more bars, or with a large font, it scrolls.
- If the columns of a table do not fit, the text columns without their own width become narrower, down to 96 dp. This
  only happens if the whole table then fits. Otherwise, all columns keep their width and the table scrolls.
- Content that scrolls fades at the edge where it continues (`endFade` in `core:chart`).

## 7. One value against another

Zoom on a number axis changes only the view. It asks for no new data, and _Use for dashboard_ is not available.

### Trend

- The time series panel with a number field as x axis. For other than one frame with rising x values, it shows an error.
- The numbers of the x field become places of the axis, so the drawing of the time series does the rest. The thresholds
  of _Connect null values_ and _Disconnect values_ are distances in the unit of x. On a logarithmic axis, a distance has
  no fixed size, so they have no effect.
- Regular distances of x never make a gap. The step of a query is a time and not a number.
- The app sees rising values as Grafana does: it looks at 50 samples and not at each value.
- Different from Grafana: The axis ends at the first and the last number, and a logarithmic one at a power. An axis with
  the scale _Symlog_ is linear. Without a frame, the panel says "No data". An x field without numbers has its own text.
- While a finger moves the chart, each calculation comes to its end, and the next one is for the newest place. The chart
  draws the first, last, lowest and highest value of each part of the axis, so no peak is lost.

### XY chart

- Options: automatic and manual series, points and lines, fixed point size and size by a field with limits, circle and
  square, line style, colour by a field, axis options, legend. The old format `xychart2` is read too.
- A touch selects the nearest point within 24 dp of the finger. A list below the chart in full screen shows the fields
  of this point.
- All points of a series share the objects of the drawing, so the drawing of a point makes none.
- More than 20,000 points are drawn with a notice that names the limit and the total. The app draws every n-th point.
- The engine checks the regular expressions that find the fields of a series before the drawing. One that is too slow or
  not valid finds no field, and the panel names it.
- Description: the number of points, and the range of x and y for each series.
- The cursor is a point and not a place on the axis, because many points can have the same place. _Next value_ goes from
  left to right through the visible points of all series.
- The options of the old format become the new ones before anything reads them. A fixed size or colour of a series
  becomes an override of its field, as in the migration of Grafana.
- A field for the size or the colour has one scale for all series. The area of a point shows its value. In the legend, a
  series with a colour field has the colour of its highest value.
- All series with the same unit share one vertical axis, also those without a unit. The first series decides the scale,
  the lowest minimum and the highest maximum are the limits, and the first title counts.
- If a value mapping of the colour field has a colour, only the mappings decide. A value without one is grey, also if
  the field has thresholds.
- If the dashboard gives an axis no title, the app makes one from the names of the fields. Such a title is never cut:
  without space for the whole text it is left out, and the description has the names. A title of the dashboard stays and
  can lose its end.
- Different from Grafana: The vertical axis fits the visible points. The outline of a point is at least 1 dp wide, so a
  pale point stays visible. Two series with the same name keep all words of it. The panel hides a point that has no
  place on a logarithmic axis. A colour ramp has 64 steps. Mappings that only have a text leave the colour to the
  field, thresholds in percent have colours, and a ramp keeps the minimum and the maximum of the field. Without a value
  for the colour, a point has the colour of its series.

### Candlestick

- Options: the five fields with the automatic names of Grafana, candles or OHLC bars, colour strategy, volume,
  additional fields, legend. A missing open value comes from the close value before it.
- A rising candle is an outline and a falling one is filled, so the direction does not depend on the colour. Up, down
  and flat use the hues of the panel.
- Below 4 dp for each candle, the app draws OHLC bars without a body. The cursor shows all five values.
- Description: the last period with its values and direction, and the lowest and highest value of the chart.
- The five values stay series of the time series model, which gives them their axes, the cursor and the list of values.
  The panel draws the candles in the place of these series. The additional fields are lines above them.
- More than 1,000 visible candles are narrower than a pixel. Neighbours then become one candle with the first open
  value, the last close value, the highest and lowest price and the highest volume. The groups stay the same while the
  user moves the chart.
- With prices, the volume has the lower seventh of the chart and an axis from zero that ends at the highest visible
  volume. The bars are pale and have an edge in the full colour.
- Different from Grafana: The body is filled or not by its own open and close value for both colour strategies. Only the
  first candle of the data can have the colour for _flat_, and in Grafana this is the first visible one. A row without a
  time is left out, and so is a price without an open or a close value. The price fields and the volume are not in the
  legend, because a candle has no single colour.

## 8. Lists

A list panel has no query, except for the logs table. Its rows are native list items and not a drawing, so they need no separate description. Each
row is at least 48 dp high. A dashboard shows as many rows as the panel has space for and the number of the others, and
full screen shows all. A snapshot keeps the rows of a dashboard list and of an annotations list. The alerts screen keeps
no alert on the phone, because an old one is misleading, and an alert list follows it. A feed is not data of the stack.
These two panels show _Not in the saved data_. The section with the recent dashboards shows it too, because a copy of them
would stay after the user clears them.

- The dashboard list has starred dashboards and a search with text, tags and folder, headings, folder names, and the
  time range and variables in the link. A tap opens the dashboard in the app. Grafana keeps "Recently
  viewed" in the browser. The app shows the dashboards that were open in the app in its place (section 6.1 of the
  [base specification](../spec.md#61-dashboards)). As in Grafana, starred ones are in this section too.
- The annotations list has the annotations that Grafana stores, the newest first. A tap opens the time of the annotation.
- The logs table has the lines of one Loki query in the table of section 6. Grafana 13.4 marks the type as `beta`, its
  schema as `experimental`, and hides it from the list of panels (`hideFromList` in `plugin.json`), so its options can
  still change.

### Alert list

- The rules of the Prometheus data source of the profile, with their alerts. Options: number, sort order, only the
  alerts of this dashboard, name, label filter, states, rules without alerts, groups by label, view as a list or as a
  number. The name and the label filter can have variables.
- The app does not read rules that Grafana manages, because section 2 of the base specification excludes them. A panel
  that names Grafana, a folder or another data source for its rules, or that only shows states of Grafana, has a message
  in place of the list. The app sends no request for it. A panel without a data source shows the rules of Prometheus,
  and the full screen says that the ones of Grafana are missing. An empty list says "No alerts in Prometheus".
- A tap on a firing row opens the alerts with its labels. Any other row opens the rules with its name, because
  Alertmanager only knows alerts that fire.
- `RuleAlertListing` is in `core:query`, because the rules of Prometheus and their labels are there. `data:prometheus`
  provides it for the contract `AlertListing` of `core:dashboard`.
- The view with a list follows the source of Grafana for the filter, the order and the groups. Prometheus gives the
  alerts of a rule in a random order, so equal alerts are in the order of their labels.
- Different from Grafana: A row has the labels that all alerts of the rule share. The number has no colour from
  thresholds and no value mapping. The states _Recovering_, _No data_ and _Error_ do not exist in Prometheus.

### Details of the dashboard list

- Grafana 9 and older saved the number of the folder. The search of Grafana 13 only gives the UID, and the API that
  knows the number is deprecated, so the section of the search has a notice. It never shows dashboards of other folders.
- The search asks Grafana for the text, and the app filters the tags and the folder. One answer then serves the starred
  dashboards and a search without a text.
- `startWith` in `core:dashboard` builds the time range and the variables of each link to a dashboard, also for the
  links of a dashboard and of a panel. In full screen, a link to the dashboard of the panel goes back to it.
- Different from Grafana: The panel has no star to tap. The dashboard has one at the top of its screen.

### Annotations list

- The app sends the request of Grafana: `GET /api/annotations` with `type=annotation`, `limit` and `tags`. It has
  `dashboardUID` only for `onlyFromThisDashboard`, and `from` and `to` only for `onlyInTimeRange`. The period is that of the
  panel, which can have a relative time of its own. An annotation needs all of the tags.
- A tag can have variables. A tag without a value is left out, because no annotation has an empty tag.
- The limit is at most 1,000, as for the annotations of a chart. A limit that is not above zero counts as 10, because
  Grafana answers a request without a limit with 100 annotations.
- A row has the text without HTML, the time or the period, the tags and the login of the author. The dashboard joins the
  last three in one line.
- `navigateBefore` and `navigateAfter` give the time around the annotation, from its start and from its end. Without a
  readable value, both are 5 minutes, as in Grafana. An annotation without a time has no action.
- An annotation of another dashboard opens this dashboard at that time, without its panel, as in Grafana. An annotation
  of the same dashboard or of none changes the time of the open dashboard. `navigateToPanel` then also opens the panel in
  full screen. If the dashboard does not have the panel any more, only the time changes.
- `AnnotationSource.list` in `core:dashboard` is the contract. `data:grafana` implements it with the code of the
  annotation queries of a chart.
- The kept rows have no author, because a kept annotation has none ([annotations.md](annotations.md#10-snapshots)).
- Different from Grafana: A tap on a tag or an author does not filter the list. The author has no picture. A unit of
  time that Grafana does not know gives 5 minutes, and Grafana starts at the year 1970 then. A new annotation is in the
  list after the next refresh. The app does not use the newer annotation API and its scopes, which are behind a feature
  flag.

### Logs table

- The type has no second table and no second reader for log lines. `PanelData.logsTable()` of `core:dashboard` makes one
  frame with the chosen columns and the `LogLine` of each row. `core:chart` draws it with the code of a table, so the
  overrides, the cell types, the footers, the order and the filters of the user work.
- `displayedFields` has the names of columns or labels. `___LOG_LINE_BODY___` is the text of the line, whatever its column
  is called. Without the option, the columns are the time, the level and the text. A name that the result does not have is
  left out.
- The level is the label `detected_level`, or else `level`. Without a mapping of the panel, each level has the colour that
  it has in a logs panel, and without a cell type it is a pill.
- `sortBy` of the table gives the order, or else the time and `sortOrder`. The time is a hidden column if it is not chosen.
- A row in full screen opens the detail of its line, as in a [logs panel](loki-logs.md#61-the-logs-panel). If
  `enableLogDetails` is off, it opens the values of the row. The links of a value are only there.
- `wrapText` applies if the fields have no such setting. `frameIndex` chooses the frame, or the first one if it does not
  exist.
- The queries, the reasons for a tile and the menu are those of a logs panel. The answer is always confidential, so
  nothing of it is kept ([offline.md](offline.md)).
- Not supported: `___OTEL_LOG_ATTRIBUTES___`, `showControls`, `showCopyLogLink`, `allowDownload`, `fieldSelectorWidth`,
  `logDetailsWidth`, `permalinkedLogId` and the filter by a value in the details. They need the pointer or the browser, or repeat what the detail
  has.
- Different from Grafana: The app measures the width of the time and of the level, and Grafana has a fixed width for them.
  A cell has the first 1,000 characters of a line. A filter and the search read the same 1,000. The option `sortOrder` also works if the
  time is not a column.

### News

- The panel first shows the host of the feed and the button "Load feed". The app loads the feed only after a tap. It
  keeps the consent for this host and this profile. The profile page can remove it.
- Grafana has no proxy for feeds, so the app asks the host directly. Section 14 has the rules.
- RSS and Atom are supported. A row has the title, the date and the first lines as plain text. A tap opens the browser.
- Images are not loaded, because each could be at another host. `showImage` is thus ignored.

### Details of the news panel

- `Profile.feedHosts` keeps the consent, so it ends with the profile. A host has its port if this is not 443. The
  consent is not a part of the stack, so a new host does not load the dashboard again.
- A feed on a private address is permitted after the consent for its host, for example a blog in the home network,
  because the app is for stacks that the user operates. The consent is for a name and not for the address behind it. The
  question thus shows the exact host and port. If the host is an address of the private or the loopback range, a
  sentence says that it is in the local network. The app does not look up a name for this sentence.
- `HttpFeedReader` in `data:news` has its own `OkHttpClient` and no edge to `core:auth`. It removes the cookies, the
  authenticator and the cache of the client that it gets, and a test gives it a client that has them.
- The app follows at most 5 redirects itself, because it has to check the host of each one. One request takes at most
  15 seconds.
- The answer of a server stays in memory for 5 minutes, also an error. A feed that needs the consent and a server that
  is not reachable are asked again at the next refresh.
- `FeedDocument` uses the pull parser `KtXmlReader` of the library XmlUtil. The library is written in Kotlin and has one
  JAR for the JVM and for Android, so the tests of the module run the parser of the phone. The parser of the framework
  behind an interface would need an Android module, a second implementation for the stack test and Robolectric. The
  library of the framework's parser cannot be a dependency, because Android has the same classes and prefers its own.
- `isHarmless` examines the text before the parser gets it, because the parser reads a whole document type before it
  reports it, and because its time for the attributes of one tag grows with their square. A document type is refused at
  each place outside of a comment or a CDATA part, and a tag can have 32 attributes. The parser can go 50 elements deep.
- The byte order mark is stronger than the encoding of the server, and that one is stronger than the name in the
  document. A name that does not fit to the bytes of the document is ignored.
- A feed has at most 100 entries. A title or a text has at most 500 characters, and an entry with a link of more than
  2,048 characters has no link, because Android stops an app that sends a larger one to the browser.
- A date of RSS can have each zone that RFC 822 names, and a year of two digits. A date with another name of a zone is
  not shown, because the same letters can be different zones.
- `foreignText` in `core:model` is the one place that prepares a text of a server outside of the stack. It removes the
  control characters and the signs that reverse the order of a text, and it cuts a long text.
- An address without a value stays empty and has a message. Without the option, the panel has the blog of Grafana.
- Different from Grafana: An entry of Atom links to its `alternate` page and not to the first link of any kind. An entry
  without content has its `summary`, and one without a date of publication the date of its update. The panel has no
  image and asks for the consent.

## 9. Diagrams

The three types share one plane with two-finger zoom, drag, "fit" and a touch on an element. In a dashboard, the plane
has no gestures, because the page scrolls. A tap opens full screen. Full screen has the button "List", which shows all
elements as text. TalkBack reads this list, because a plane has no natural order.

### The plane

- `feature:dashboards` chooses between `core:chart` and `core:diagram`, because `core:diagram` depends on `core:chart`.
- The files of Grafana come through the port `GrafanaFiles` of `core:dashboard`. A path has only letters, digits,
  hyphens, underscores and dots between its slashes, so it cannot lead to another host or out of `public/`. A file loads
  once per profile and session. A failure is not kept. A file has at most 5 MB, and the download ends at that size.
- An icon has 5 seconds to load. Without its icon, an element shows its values.
- The plane limits the zoom between the whole picture and 4 dp for one unit, or the limit of the type. A double tap
  zooms by 2, and from the largest size it shows all again. The plane has no handler for the back gesture, so the
  predictive back animation of the dashboard works.
- The target of an element is at least 48 dp. If targets overlap, the element below the finger wins, then the nearest.
- The texts on a plane scale with the zoom and not with the font size of Android. The limit of 8 sp uses the font size,
  so with a large font the user has to zoom in earlier. The list and the card have the font size of Android.
- An entry of the list moves its element to the middle, at a size where one unit is at least 1 dp times the font scale.
- No diagram shows a data link or an action, so no address of a dashboard is opened.
- A selection is stored by an identity that a refresh keeps, for example the ID of a node, the ID of a span or the path
  of the names in a flame graph. Each new scene looks for it. If it is not there, the card closes and a notice names the
  lost element. No part keeps an index into a scene outside of the scene, because the next data can have fewer elements.
- A scene has all paths, brushes, images and texts before its first frame, so a frame makes no such object for an
  element. The lists of functions and spans are sorted and searched outside of the main thread.
- Each number of a dashboard or of the data has a limit where the app reads it, because a huge number, `NaN` or an
  infinite one stops the drawing: 1,000,000 units for a place on the plane or a size, 1,000 for the radius of a node,
  100 for the width of an edge, and 0 to 1 for the weight of a heatmap.

### Node graph

- Data: the frames with nodes and edges and their field names in Grafana. Nodes alone and edges alone also work.
- Shown: title, subtitle, two values, arcs, colour, icon, radius, and edges with values, thickness, dashes and arrows.
- The layered layout is own code, because a port of `d3-force` is not permitted (section 2): layers by the longest path,
  order by the mean of the neighbours, from top to bottom on a narrow screen. The force layout uses it too. Grid and
  fixed positions are as in Grafana. The place of a node has no meaning in the data.
- At most 200 nodes are drawn, as in Grafana. A touch on a node marks its neighbours and shows its details.
- At most 1,000 edges are drawn, the first ones of the data. Grafana has no limit. A notice says how many are missing.
- The shape of the panel gives the direction and not the width of the window. The edges go down if the panel is higher
  than wide.
- A layer with more nodes than 8, or than 1.2 times the square root of its nodes, gets several rows. Nodes without an
  edge are the last layer. An edge that jumps over layers goes around their nodes, as long as all edges together need at
  most 2,000 such points.
- Different from Grafana: a notice says how many nodes are missing, and there are no markers to open them. An edge to
  its own node is a circle. An edge starts below the name of its node. The value of an edge is always visible above 8
  sp.
- Ignored: `zoomMode`, data links, the context menu, the sorting by a value in the legend, and `isinstrumented`.

### Geomap

- The base map is the outline of the countries. Grafana itself serves it as `public/maps/countries.geojson`, so the app
  asks no other server. The outlines and the places of the gazetteer load once per session.
- The app loads no map tiles. The default base map of Grafana is CARTO, whose terms count the requests of each user of
  the app and ask for a key. OpenStreetMap forbids offline use of its tiles and can block an app without notice. A tile
  server also learns which place the user looks at. A panel with another base map has a notice that the app shows
  outlines.
- Layers: markers with size, colour and text, last point, route, heatmap, network, and GeoJSON files that Grafana
  serves. The layers _photos_, _day and night_ and files of other hosts are not shown, and the notice names them.
- Locations: automatic, coordinates, geohash, and lookup in the gazetteer files of Grafana.
- A touch selects a marker and shows its fields. The start view of the panel works.
- One unit of the plane is one pixel at the zoom level 0 of Grafana. The start view is an area and not a zoom level, so
  a phone shows the area that Grafana shows in its panel. A single point without a largest zoom starts at zoom level 6.
  The plane ends at zoom level 14, because the outlines have no details for more.
- The lines of longitude and latitude are always there, at least 72 dp apart, because a base without tiles has few
  landmarks.
- A mark has an opaque border and only its area is transparent, so its contrast stays at least 3:1.
- A notice says which layer has no field with a place, and how many rows have no known place. A file has 10 seconds to
  load. Without the outlines, the map only has its layers.
- Marks that look the same and are less than 2 dp apart are drawn one time. The warmth of a heatmap is calculated in
  cells of a fifth of its reach. So 20,000 rows move without a stop.
- Different from Grafana: the world is there one time. The last point is a dot in a ring, because the symbol of Grafana
  is a file of another host. An arrow of a network ends at the edge of its node. A text in the middle of a symbol goes
  below it. A symbol that is not a path is a disc. The areas of a GeoJSON file have no details. The colours of a heatmap
  come from the colour scheme of its field, or else from yellow to red.
- Ignored: `minZoom`, `maxZoom` and `noRepeat` of the view, `shared`, `dashboardVariable`, `controls`, `tooltip`,
  variables in the address of a GeoJSON file, and symbols that come from a field.

### Canvas

- A canvas panel has fixed sizes in pixels for a desktop. The app lays it out for the size that the panel has in Grafana
  on a window of 1600 pixels, and scales the whole picture to the width of the phone. The dashboard does not store the
  size of the window, so 1600 pixels are an assumption. The app does not move elements.
- Elements: metric value, text, rectangle, ellipse, triangle, cloud, parallelogram, server, icon, and connections with
  colour, width, direction and corners. Colours, texts and sizes from a field use the last value, as in Grafana.
- Text below 8 sp after the scaling is not drawn in the dashboard. Full screen starts with the whole picture, and the
  list shows all texts and values.
- An icon is a file of Grafana with one path in a square, which the app reads itself. An image of another host is a
  frame with the host name.
- A button shows its label and a lock, and it does nothing, because its action can send any request to any server.
  Drones and wind turbines are a frame with the value.
- The picture is cut to the elements and their connections. An empty margin of the panel is not visible, and an element
  outside of the panel is.
- A text that is too small to read is a bar in its place. Without it, a canvas that only has texts would be an empty
  area.
- A text on another element gets a colour with enough contrast to it. On an image, it has an area of its own.
- An image comes only from `public/` of the Grafana of the profile, as an image of pixels. `core:auth` has a limit of
  bytes for one request, so a larger file ends the download. An SVG file as a background is a frame with its name,
  because the app only reads the icons. An image has 10 seconds to load.
- The panel shows no notice for an image that is missing. The frame and the list have its host or its file.
- Different from Grafana: the colour of a field uses its range over all series and not only its own values. The dashes
  of a connection and the lamps of a server do not move. The arrow of a connection ends at its element, and Grafana
  starts it before the element.
- Ignored: `panZoom`, `zoomToContent`, `showAdvancedTypes`, `inlineEditing`, `tooltip`, data links, actions, and
  the template mode of a text. Elements in a frame that is inside of another frame are not drawn, because Grafana no
  longer makes them.

## 10. Profiles and traces

### Flame graph

- Data: `level`, `value`, `self`, `label`, and the fields of a comparison.
- Full screen has two views: "Functions", a list with own and total value that can be sorted and searched, and "Graph".
  A narrow screen starts with "Functions", because most names do not fit into a bar on a phone.
- A bar is 24 dp high. A touch selects the nearest bar and shows its name, value and share. "Focus" makes it the full
  width. "Reset" goes back. Bars below 1 dp become one grey bar, as in Grafana.
- Colours by value or by package. A comparison uses a ramp with a neutral middle, and the list has a sign for each
  change. The call tree and the sandwich view are left out, because the list and "Focus" answer the same questions.
- Description: the total, and the five functions with the highest own value.
- The graph is a list of rows and not the plane, because only its width has a meaning. Each row draws its own bars, so
  only the visible rows cost time. "Focus" is the zoom.
- Focus and selection are stored as the path of names, so they stay after a refresh.
- A comparison uses blue and red and not green and red, which not all people can tell apart.
- A tap on a function of the list opens the graph at its most expensive call.
- For TalkBack, a row of the graph has an action for each of its five widest calls, and _Next calls_ goes to the next
  five. After the last ones, _First calls_ goes back. The description has the names of these five calls and their place
  in the row, and TalkBack reads it again after such an action. A menu with hundreds of actions would be of no use.
- Limit: a call in a grey bar has no action, because a touch does not reach it either. "Focus" on a call above it makes
  it wider, and "Functions" has each function.
- Different from Grafana: a chain of similar calls is not joined into a group. A sort order has one direction. A bar has
  the name without its import path. The calls below a bar that is too narrow are not drawn.

### Traces

- The panel shows one trace as a list of spans. A row has the service, the operation, the duration and a thin bar for
  its place in the trace. An indent shows the depth, up to 5 steps. Deeper spans show the number of their level.
- A tap opens the attributes, the events and the status. A child list can be closed. An error has a mark.
- A search field finds text in names and attributes. Filters, span graph and links are left out.
- The data comes from the data source of the panel. The app has no search for traces.
- Description: the name of the first span, the number of spans, the duration and the number of errors.
- The app never keeps a trace on the device. A span has the parameters and the headers of a request, which can be a
  token, so it is the same class of data as a log line. `ConfidentialContent.kt` of `core:dashboard` has the one rule
  for both. It applies to each traces panel, to a frame that the data source shows as a trace, and to a frame with the
  field `spanID`, also in a panel of another type or in one that shows the result of such a panel. The snapshot, the
  read in the background and the widgets use it. A flame graph is kept, because it only has the names of functions.
- Limit: a frame that does not say that it is a trace, and whose field `spanID` has another name, for example after a
  query with an alias, is not recognized as a trace. If it is not in a traces panel, the app stores it as other data.
- A card shows the first rows that fit as a whole. The search and the details are only in full screen.
- The details are a sheet. An address in them is text, so the panel opens nothing.
- Each service has the next colour of the list that Grafana uses for packages, in the order of the spans.
- Different from Grafana: a search shows only the spans that match, and Grafana marks them in the whole tree. Spans that
  a data source has joined or left out have no mark of their own. The old form of a trace in one JSON field is not
  read. A span in a circle of parents is left out, as in Grafana.

## 11. Modules

| Module               | Type    | Part                                                                      |
| -------------------- | ------- | ------------------------------------------------------------------------- |
| `core:dashboard`     | JVM     | Frame types, panel contents, ports of the lists, reducers and field names |
| `core:transform`     | JVM     | The transformations, histogram buckets, heatmap cells. Implements a port  |
| `core:chart`         | Android | The types of sections 5 to 7, the horizontal axis, `ColorRamp`            |
| `core:diagram`       | Android | Plane, node graph, geomap, canvas, flame graph, traces                    |
| `data:grafana`       | JVM     | The options of each type, dashboard list, static files                    |
| `core:query`         | JVM     | The alert list from `RuleSource`, which `data:prometheus` provides        |
| `data:news`          | JVM     | The feed with an HTTP client of its own                                   |
| `feature:dashboards` | Android | The list panels, the choice between chart, diagram and list, the consent  |

Section 4.3 of the base specification has the graph of the modules.

- `PanelContent` has the sealed groups `Chart`, `Plot`, `Diagram` and `Listing`. A type without a drawing is
  `Unsupported`. Each `when` stays exhaustive.
- `PanelData` has a list of items for the list panels.

## 12. Not included

- External plugins, editing of any panel, and the actions of all panels.
- Map tiles, exemplars, and the multi-row tooltip of the browser.
- The render mode per row of the text panel in Grafana 13.4, and the image, JSON and Markdown cells of a table.

## 13. Tests and test stack

- The tests of Grafana for each ported file are ported with it. The heatmap panel and the standard transformations each
  have about 300 of them. Tests of React components are not ported.
- Recorded answers of the test stack are the fixtures of the parsers. The converter tests of the Prometheus data source
  have frames of native histograms. Flame graph, node graph and trace frames come from the test data of Grafana.
- Prometheus of the test stack has `scrape_native_histograms` and `always_scrape_classic_histograms` for its own job.
- Grafana of the test stack has a TestData data source, which is a part of its package. `csv_content` and `csv_file`
  give fixed frames for each type. `raw_frame`, `flame_graph`, `node_graph` and `trace` run only in the browser.
- The dashboards of the types are `panel-data`, `panel-distributions`, `panel-categories`, `panel-xy`, `panel-lists`,
  `panel-diagrams`, `panel-profiles`. Caddy serves a fixed feed for the news panel.
- The panel _Unsupported panel_ of the dashboard `panel-options` has the type of an invented external plugin.
- `stackTest`: the values of each source after its transformations, native and classic buckets of one metric, a shared
  query, a TestData query, the static files, and the lists with a Viewer login.
- Screen images: each type in light and dark, on a phone and a wide window, without data, with one value, with too many
  values, with large text. An image test of each ramp checks its contrast and its direction.
- The TalkBack text of each type has a test. Each type with gestures has a test for a tap, and for a scroll of the
  dashboard that starts on the panel.
- `NoticeTest` compares the origin lines in the sources with `NOTICE.md`, in both directions. It cannot find a ported
  file that has no origin line, because nothing in the text shows where it is from. A review thus has to compare new
  files with the source of Grafana.

## 14. Security

### One panel never ends the app

- `PanelBoundary` in `core:chart` is around each panel. A calculation that throws, also an `Error`, is an error state of
  this panel, and the log gets only the type of the error. New data starts the calculation again. `PanelWork` in
  `core:dashboard` does the same for the queries and the transformations of a panel.
- An exception in the layout or in a drawing cannot be caught there. So the inputs have limits, and `HostileNumbersTest`
  of `core:chart` and of `core:diagram` draws each type as a card and in full screen with extreme numbers, times and
  options.
- The limits: 100 decimals, 100 levels of nested JSON, 100 panels for one result of `-- Dashboard --`, 5,000,000 cells
  of a frame, 20,000 places of a map layer, 2,048 signs of an address. A panel above a limit has a message or a notice.
- The result of a `-- Dashboard --` source is calculated once in each round. A panel is visited once.
- `addressOpener()` in `core:ui` is the only way to open an address of a dashboard. The sheet shows the host, so a link
  whose text names another page cannot hide its target. It refuses what is not HTTP or HTTPS.
- An address is never resolved while the screen is drawn. `isLocalAddress` reads only the text, and it knows the short
  forms `127.1` and `2130706433` that a browser accepts. It refuses leading zeros, because systems read them
  differently.
- The permission for the server of a news feed ends when the Grafana address of the profile changes.

### A problem is always visible

- No state is shown by its colour only. A mark or a text is next to it, also for TalkBack.
- A card that has no space for all of its entries ends with their number, and with the mark of the worst state in them.
  `MoreItems` and `FittingRows` in `core:chart` do this for all types.
- A mark that stands for several bars with different colours is neutral. With the colour of one bar, it could say that
  all are fine.

### Requests, texts and images

- The app never sends a request because of an action, a button or a link in the options of a panel.
- The feed uses a separate HTTP client without credentials, cookies and user certificates. Only HTTPS is permitted. A
  redirect to another host needs a new consent. An answer is at most 1 MB, and XML with a document type is refused.
- A feed text, a label and a name from a frame are plain text. HTML is removed and not drawn.
- An image has at most 4096 x 4096 pixels and 5 MB, and the app decodes it in the size that it draws.
- A regular expression can come from any editor of the dashboard. Its time and its memory have a limit, as "Regular
  expressions of a dashboard" below says.

### Annotations and alert states

- Only a time series and a state timeline show the events of [annotations.md](annotations.md), as in Grafana.
  `hasEvents` in `core:chart` is the only rule for this. It also applies to the text of TalkBack, the values at the
  cursor and the actions in full screen.
- The places of the marks are calculated with the layout of the chart, outside of the main thread.
- An answer of a server has at most 16 MB, and a file of Grafana can have a smaller limit. `ByteLimit` in `core:auth`
  applies both, and an answer above the limit is the error `AnswerTooLarge`.
- `FeedPermissions` is in `core:dashboard`, because a feature module must not read the profiles without `OwnProfile`. It
  only changes the profile that the dashboard was loaded with.

### Regular expressions of a dashboard

Grafana runs the expressions of a variable, an override, a value mapping, a transformation and the option _Fields_ of a
value panel with the engine of the browser. The app has its own engine for them, in the package `regex` of
`core:dashboard`. Neither RE2/J nor the engine of Android is an alternative, because each of them reads some patterns
differently without an error. The app also cannot stop the engine of Android. A deadline in `CharSequence.charAt` works
only in the engine of Java, because Android copies the text and searches it in native code.

| JavaScript                                               | RE2/J                    | Engine of Java and Android          |
| -------------------------------------------------------- | ------------------------ | ----------------------------------- |
| `(?=)`, `(?!)`, `(?<=)`, `(?<!)`, `\1`, `\k<name>`       | refused                  | a reference to an empty group fails |
| Groups in a repetition start empty in each round         | keep the old text        | keep the old text                   |
| `[]` and `[^]`                                           | refused                  | refused                             |
| `[a[b]]`, `[a&&b]` and `[[:alpha:]]` have no meaning     | `[[:alpha:]]` is a class | a union and an intersection         |
| `\A`, `\z`, `\Q`, `\a` and `\p` are the letter           | have a meaning           | have a meaning                      |
| `\u0041`, `[\b]`, a name such as `_a`                    | refused                  | `[\b]` and `_a` are refused         |
| `\s` has all spaces of Unicode                           | only ASCII               | Java only ASCII, Android all        |
| `.`, `^` and `$` know the line ends `\r`, U+2028, U+2029 | only `\n`                | also U+0085                         |
| Flag `i` does not make `k` equal to the Kelvin sign      | equal                    | depends on the version              |
| A sign outside of the basic plane counts as two          | one                      | one                                 |
| `(?i)`, `(?>a)` and `a++` are errors                     | `(?i)` has a meaning     | have a meaning                      |

- The engine has the grammar of ECMAScript 2025 without the flags `u` and `v`, with annex B. Grafana permits only the
  flags `g`, `i`, `m`, `y` and `s`, in this order. `\d`, `\w` and `\b` know only ASCII.
- A replacement has `$1`, `$&`, `` $` ``, `$'`, `$$` and `$<name>`, in _Rename fields by regex_ and in a value mapping.
- `DashboardRegex` is the only entry point, with `parse`, `finds`, `findAll` and `replacedBy`. Its KDoc has the grammar.
- The test `JavaScriptRegexTest` compares the engine with results of Node.js: the cases of `javascript-regex.json` and
  12,000 random patterns with a fixed seed. The script `core/dashboard/src/test/node/javascript-regex.js` writes both.
- The app refuses what is not valid in JavaScript, and also two groups with the same name, the form `(?i:a)`, and more
  than 200 levels of groups. The first two are new in ECMAScript 2025, and not every browser has them.
- An expression has one limit for all texts of one calculation: 10,000,000 steps, and 50 more for each sign of the
  texts. A usual pattern therefore never reaches it with a large result. The text of a replacement counts too. There is
  no limit for the length of a text, because the steps already limit the work. The search also stops when the coroutine
  of the panel or the variable is cancelled.
- A search keeps at most 4,000,000 numbers (16 MB) for the way back. A pattern has at most 100,000 signs. A repetition
  is a counter and not a copy of its content, so `a{1000000000}` needs no memory.
- A refused expression always has a message with the expression and the cause. A transformation is an error of its
  panel. An override or a mapping has no effect, the option _Fields_ chooses no field, and the panel has a notice. A
  variable keeps its value, and its button has a mark. The app checks the overrides and the mappings outside of the main
  thread, before it draws the panel. The drawing makes some texts itself, for example the parts of a pill. If an
  expression is slow only for them, the notice appears with the drawing. A widget has no notices, so it shows an error
  and not the value.
- A widget never shows a value that the app cannot calculate, because it has no space for a notice. This applies to a
  missing transformation, also in a panel whose result the panel shows, to a refused expression, and to a variable with
  several values. The widget shows _Cannot show this panel_, and the app deletes the value from before. The setup
  of the widget lists a panel of its type with a missing transformation with the reason, and the user cannot choose it.
- The snapshot of a dashboard keeps the names of the missing transformations with the data, so the panel has its notice
  without a connection too.
- One difference to Grafana is on purpose. With the flag `g`, Grafana continues the search for the next field at the
  place where the last one ended, so an override can miss a field. The app starts each search at the start of the name.
