# Notice

The files that were written for DragonEye are licensed under the GNU General
Public License, version 3 or any later version. See [LICENSE](LICENSE).

DragonEye behaves like Grafana, so it also contains code that was ported to Kotlin
from Grafana and uPlot. A ported file stays under the licence of its origin. The
KDoc of each ported declaration names the origin, and the tables below list all
files. A file can also have code of DragonEye in it, and a file with two origins
is in two tables.

Because some files are under the AGPL-3.0-only, the app as a whole is distributed
under the terms of the GNU Affero General Public License, version 3. Section 13 of
the GPL-3.0 and of the AGPL-3.0 permits this combination.

`gradle check` fails if a ported file or a drawable is missing here.

## Grafana, AGPL-3.0-only

Copyright Grafana Labs. The files come from
[Grafana 13.4.0](https://github.com/grafana/grafana/tree/v13.4.0). The ones with
the mark ¹ come from the Prometheus plugin 13.2.5, which is a part of that
version. The text of the licence is at
<https://www.gnu.org/licenses/agpl-3.0.txt>.

| File                                                                                                              | Upstream file                                                                                                                                                                                                                                                                                                                                      |
| ----------------------------------------------------------------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/BinaryUnitIds.kt`                            | `public/app/core/components/TimeSeries/utils.ts`                                                                                                                                                                                                                                                                                                   |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/ThresholdRanges.kt`                          | `public/app/core/components/TimelineChart/utils.ts`                                                                                                                                                                                                                                                                                                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/TimelineRows.kt`                             | `public/app/core/components/TimelineChart/utils.ts`                                                                                                                                                                                                                                                                                                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/DrawTimeline.kt`                             | `public/app/core/components/TimelineChart/timeline.ts`                                                                                                                                                                                                                                                                                             |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/TimelineRowsTest.kt`                         | `public/app/core/components/TimelineChart/utils.test.ts`                                                                                                                                                                                                                                                                                           |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/OptionFilter.kt`                | `public/app/features/variables/query/reducer.ts`                                                                                                                                                                                                                                                                                                   |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/OptionOrder.kt`                 | `public/app/features/variables/query/reducer.ts`                                                                                                                                                                                                                                                                                                   |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/RepeatPositions.kt`             | `public/app/features/dashboard/state/DashboardModel.ts`, `public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.tsx`                                                                                                                                                                                                          |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/interpolation/DateFormatTest.kt`          | `public/app/features/templating/template_srv.test.ts`                                                                                                                                                                                                                                                                                              |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/interpolation/FormatVariableValueTest.kt` | `public/app/features/templating/formatVariableValue.test.ts`                                                                                                                                                                                                                                                                                       |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/RepeatPositionTest.kt`          | `public/app/features/dashboard-scene/scene/layout-default/DashboardGridItem.test.tsx`                                                                                                                                                                                                                                                              |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/VariableOptionsTest.kt`         | `public/app/features/variables/query/reducer.test.ts`                                                                                                                                                                                                                                                                                              |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/completion/PromqlCompletion.kt`                   | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.ts`, `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/data_provider.ts`, `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/monaco-completion-provider.ts` ¹ |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/completion/PromqlFunctions.kt`                    | `packages/grafana-prometheus/src/promql.ts` ¹                                                                                                                                                                                                                                                                                                      |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/completion/SelectorText.kt`                       | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.ts`, `packages/grafana-prometheus/src/escaping.ts`, `packages/grafana-prometheus/src/utf8_support.ts` ¹                                                                                                                                      |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/BuiltInVariables.kt`                       | `packages/grafana-prometheus/src/querybuilder/parsingUtils.ts` ¹                                                                                                                                                                                                                                                                                   |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/RangeModifier.kt`                          | `packages/grafana-prometheus/src/rangeModifiers.ts` ¹                                                                                                                                                                                                                                                                                              |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/SelectorLabels.kt`                         | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts` ¹                                                                                                                                                                                                                                          |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/Situation.kt`                              | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts` ¹                                                                                                                                                                                                                                          |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/SituationFinder.kt`                        | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.ts` ¹                                                                                                                                                                                                                                          |
| `core/query/src/test/kotlin/org/dr460nf1r3/dragoneye/core/query/completion/PromqlCompletionTest.kt`               | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/completions.test.ts` ¹                                                                                                                                                                                                                                   |
| `core/query/src/test/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/SituationFinderTest.kt`                    | `packages/grafana-prometheus/src/components/monaco-query-field/monaco-completion-provider/situation.test.ts` ¹                                                                                                                                                                                                                                     |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/AutoLegend.kt`                                | `packages/grafana-prometheus/src/result_transformer.ts` ¹                                                                                                                                                                                                                                                                                          |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/GaugeMarkers.kt`                              | `public/app/plugins/panel/gauge/migrations.ts`                                                                                                                                                                                                                                                                                                     |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/LabelTable.kt`                                | `packages/grafana-prometheus/src/result_transformer.ts` ¹                                                                                                                                                                                                                                                                                          |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/OldTableFooter.kt`                            | `public/app/plugins/panel/table/migrations.ts`                                                                                                                                                                                                                                                                                                     |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/VariableOptions.kt`                           | `public/app/features/variables/custom/reducer.ts`, `public/app/features/variables/interval/reducer.ts`                                                                                                                                                                                                                                             |

## Grafana, Apache-2.0

Copyright 2014-2021 Grafana Labs. The files come from the packages of
[Grafana 13.4.0](https://github.com/grafana/grafana/tree/v13.4.0) that Grafana
licenses under the Apache-2.0. They were changed: the code is Kotlin instead of
TypeScript, and only the parts that DragonEye needs were ported. The text of the
licence is at <https://www.apache.org/licenses/LICENSE-2.0.txt>.

The notice of Grafana also names its own origin: "This software is based on
Kibana: Copyright 2012-2013 Elasticsearch BV".

| File                                                                                                      | Upstream file                                                                                                                                                                      |
| --------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/AxisKey.kt`                          | `packages/grafana-ui/src/components/uPlot/internal.ts`                                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/CalculatedText.kt`                   | `packages/grafana-ui/src/components/uPlot/utils.ts`                                                                                                                                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/GaugeRange.kt`                       | `packages/grafana-ui/src/components/RadialGauge/ThresholdsBar.tsx`                                                                                                                 |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/PanelFields.kt`                      | `packages/grafana-data/src/field/fieldOverrides.ts`                                                                                                                                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/PercentChange.kt`                    | `packages/grafana-ui/src/components/BigValue/PercentChange.tsx`                                                                                                                    |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/ReducedValues.kt`                    | `packages/grafana-data/src/field/fieldDisplay.ts`                                                                                                                                  |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/TableColumns.kt`                     | `packages/grafana-ui/src/components/Table/TableNG/utils.ts`                                                                                                                        |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/TableFooter.kt`                      | `packages/grafana-ui/src/components/Table/TableNG/components/SummaryCell.tsx`                                                                                                      |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/TablePills.kt`                       | `packages/grafana-ui/src/components/Table/TableNG/Cells/PillCell.tsx`                                                                                                              |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/DrawGauge.kt`                        | `packages/grafana-ui/src/components/RadialGauge/RadialArcPathEndpointMarks.tsx`, `packages/grafana-ui/src/components/RadialGauge/RadialBarSegmented.tsx`                           |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/DrawThresholds.kt`                   | `packages/grafana-ui/src/components/uPlot/config/UPlotThresholds.ts`                                                                                                               |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/GaugeFrame.kt`                       | `packages/grafana-ui/src/components/RadialGauge/utils.ts`                                                                                                                          |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/SeriesPoints.kt`                     | `packages/grafana-ui/src/components/uPlot/config/UPlotSeriesBuilder.ts`                                                                                                            |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/CountUnits.kt`                     | `packages/grafana-data/src/valueFormats/categories.ts`                                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/Currencies.kt`                     | `packages/grafana-data/src/valueFormats/categories.ts`                                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/DateUnits.kt`                      | `packages/grafana-data/src/field/displayProcessor.ts`, `packages/grafana-data/src/valueFormats/dateTimeFormatters.ts`                                                              |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/DurationUnits.kt`                  | `packages/grafana-data/src/valueFormats/dateTimeFormatters.ts`                                                                                                                     |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ElapsedUnits.kt`                   | `packages/grafana-data/src/valueFormats/dateTimeFormatters.ts`                                                                                                                     |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/FieldDisplay.kt`                   | `packages/grafana-data/src/field/displayProcessor.ts`, `packages/grafana-data/src/field/scale.ts`                                                                                  |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/FieldName.kt`                      | `packages/grafana-data/src/field/fieldState.ts`                                                                                                                                    |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/FixedUnits.kt`                     | `packages/grafana-data/src/valueFormats/categories.ts`                                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/GrafanaUnits.kt`                   | `packages/grafana-data/src/valueFormats/valueFormats.ts`                                                                                                                           |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/MappedValue.kt`                    | `packages/grafana-data/src/utils/valueMappings.ts`                                                                                                                                 |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/NumberText.kt`                     | `packages/grafana-data/src/valueFormats/baseFormatters.ts`                                                                                                                         |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/PlainUnits.kt`                     | `packages/grafana-data/src/valueFormats/arithmeticFormatters.ts`, `packages/grafana-data/src/valueFormats/baseFormatters.ts`                                                       |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/PrefixedUnits.kt`                  | `packages/grafana-data/src/valueFormats/categories.ts`                                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ScaledUnits.kt`                    | `packages/grafana-data/src/valueFormats/baseFormatters.ts`, `packages/grafana-data/src/valueFormats/symbolFormatters.ts`, `packages/grafana-data/src/valueFormats/valueFormats.ts` |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ThresholdStep.kt`                  | `packages/grafana-data/src/field/thresholds.ts`                                                                                                                                    |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/TimeLabels.kt`                     | `packages/grafana-data/src/datetime/formats.ts`                                                                                                                                    |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/GridSize.kt`                         | `packages/grafana-ui/src/utils/squares.ts`                                                                                                                                         |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/LinearAxis.kt`                       | `packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts`                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/LogAxis.kt`                          | `packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts`                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/Reduction.kt`                        | `packages/grafana-data/src/transformations/fieldReducer.ts`                                                                                                                        |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/Runs.kt`                             | `packages/grafana-data/src/transformations/transformers/nulls/nullInsertThreshold.ts`, `packages/grafana-data/src/transformations/transformers/nulls/nullToUndefThreshold.ts`      |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/Stacking.kt`                         | `packages/grafana-ui/src/components/uPlot/utils.ts`                                                                                                                                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/StepDecimals.kt`                     | `packages/grafana-ui/src/components/uPlot/config/UPlotAxisBuilder.ts`                                                                                                              |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/SymmetricLogAxis.kt`                 | `packages/grafana-ui/src/components/uPlot/config/UPlotScaleBuilder.ts`                                                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/TimeDetail.kt`                       | `packages/grafana-ui/src/components/uPlot/config/UPlotAxisBuilder.ts`                                                                                                              |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/panel/BarGaugePanel.kt`                   | `packages/grafana-ui/src/components/BarGauge/BarGauge.tsx`                                                                                                                         |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/panel/StatPanel.kt`                       | `packages/grafana-ui/src/components/BigValue/BigValueLayout.tsx`                                                                                                                   |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/panel/ValueGrid.kt`                       | `packages/grafana-ui/src/components/VizRepeater/VizRepeater.tsx`                                                                                                                   |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/data/ReducedValuesTest.kt`                | `packages/grafana-data/src/field/fieldDisplay.test.ts`                                                                                                                             |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/GaugeFrameTest.kt`                   | `packages/grafana-ui/src/components/RadialGauge/utils.test.ts`                                                                                                                     |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ElapsedUnitsTest.kt`               | `packages/grafana-data/src/valueFormats/dateTimeFormatters.test.ts`                                                                                                                |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/FieldDisplayTest.kt`               | `packages/grafana-data/src/field/displayProcessor.test.ts`                                                                                                                         |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/FieldNameTest.kt`                  | `packages/grafana-data/src/field/fieldState.test.ts`                                                                                                                               |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/NumberTextTest.kt`                 | `packages/grafana-data/src/valueFormats/valueFormats.test.ts`                                                                                                                      |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ScaledUnitsTest.kt`                | `packages/grafana-data/src/valueFormats/symbolFormatters.test.ts`                                                                                                                  |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/UnitFormatTest.kt`                 | `packages/grafana-data/src/valueFormats/valueFormats.test.ts`                                                                                                                      |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/format/ValueMappingTest.kt`               | `packages/grafana-data/src/field/displayProcessor.test.ts`                                                                                                                         |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/ReductionTest.kt`                    | `packages/grafana-data/src/transformations/fieldReducer.test.ts`                                                                                                                   |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/StackingTest.kt`                     | `packages/grafana-ui/src/components/uPlot/utils.test.ts`                                                                                                                           |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/interpolation/ValueEscape.kt`     | `packages/grafana-data/src/text/string.ts`                                                                                                                                         |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/QueryInterval.kt`            | `packages/grafana-data/src/datetime/rangeutil.ts`                                                                                                                                  |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/TextRange.kt`                | `packages/grafana-data/src/datetime/rangeutil.ts`                                                                                                                                  |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/TimeMath.kt`                 | `packages/grafana-data/src/datetime/datemath.ts`                                                                                                                                   |
| `core/dashboard/src/main/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/DashboardRegex.kt`      | `packages/grafana-data/src/text/string.ts`                                                                                                                                         |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/FiscalTimeTest.kt`           | `packages/grafana-data/src/datetime/datemath.test.ts`                                                                                                                              |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/GrafanaDateMathTest.kt`      | `packages/grafana-data/src/datetime/datemath.test.ts`                                                                                                                              |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/time/GrafanaRangeTest.kt`         | `packages/grafana-data/src/datetime/rangeutil.test.ts`                                                                                                                             |
| `core/dashboard/src/test/kotlin/org/dr460nf1r3/dragoneye/core/dashboard/variables/GrafanaRegexTest.kt`    | `packages/grafana-data/src/text/string.test.ts`                                                                                                                                    |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/FieldMatchers.kt`                     | `packages/grafana-data/src/transformations/matchers/nameMatcher.ts`                                                                                                                |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/Frames.kt`                            | `packages/grafana-data/src/dataframe/DataFrameJSON.ts`                                                                                                                             |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/PercentLimits.kt`                     | `packages/grafana-ui/src/components/SingleStatShared/SingleStatBaseOptions.ts`                                                                                                     |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/SeriesName.kt`                        | `packages/grafana-data/src/field/fieldState.ts`, `packages/grafana-data/src/utils/labels.ts`                                                                                       |
| `data/grafana/src/main/kotlin/org/dr460nf1r3/dragoneye/data/grafana/ServerExpression.kt`                  | `packages/grafana-runtime/src/utils/expressionRef.ts`                                                                                                                              |
| `data/grafana/src/test/kotlin/org/dr460nf1r3/dragoneye/data/grafana/FramesTest.kt`                        | `packages/grafana-data/src/dataframe/DataFrameJSON.test.ts`                                                                                                                        |
| `data/grafana/src/test/kotlin/org/dr460nf1r3/dragoneye/data/grafana/PanelParserTest.kt`                   | `packages/grafana-ui/src/components/SingleStatShared/SingleStatBaseOptions.test.ts`                                                                                                |
| `data/grafana/src/test/kotlin/org/dr460nf1r3/dragoneye/data/grafana/SeriesNameTest.kt`                    | `packages/grafana-data/src/field/fieldState.test.ts`, `packages/grafana-data/src/utils/labels.test.ts`                                                                             |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/time/CalendarWindow.kt`                   | `packages/grafana-ui/src/components/DateTimePickers/options.ts`                                                                                                                    |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/time/LastWindows.kt`                      | `packages/grafana-ui/src/components/DateTimePickers/options.ts`                                                                                                                    |
| `feature/dashboards/src/main/kotlin/org/dr460nf1r3/dragoneye/feature/dashboards/time/RefreshIntervals.kt` | `packages/grafana-ui/src/components/RefreshPicker/RefreshPicker.tsx`                                                                                                               |

## PromQL grammar, Apache-2.0

Copyright The Prometheus Authors. The files come from
[`@prometheus-io/lezer-promql` 0.313.3](https://github.com/prometheus/prometheus/tree/v3.13.3/web/ui/module/lezer-promql).
They were changed: the code is Kotlin instead of JavaScript, and the tables of the
parser are constants. The text of the licence is at
<https://www.apache.org/licenses/LICENSE-2.0.txt>.

| File                                                                                     | Upstream file   |
| ---------------------------------------------------------------------------------------- | --------------- |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/PromqlGrammar.kt` | `src/tokens.js` |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/promql/PromqlTables.kt`  | `src/parser.js` |

## Lezer, MIT

The files come from [`@lezer/lr` 1.4.10](https://github.com/lezer-parser/lr/tree/1.4.10).

MIT License

Copyright (C) 2018 by Marijn Haverbeke <marijn@haverbeke.berlin> and others

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.

| File                                                                                     | Upstream file                  |
| ---------------------------------------------------------------------------------------- | ------------------------------ |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/Actions.kt`        | `src/constants.ts`             |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/ActionTable.kt`    | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/DecodeTable.kt`    | `src/decode.ts`                |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/GotoTable.kt`      | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/Grammar.kt`        | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/NodeBuffer.kt`     | `src/stack.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/Parse.kt`          | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/ParseStack.kt`     | `src/stack.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/Recovery.kt`       | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/StackChoice.kt`    | `src/parse.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/StackLookahead.kt` | `src/stack.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/StackRecovery.kt`  | `src/stack.ts`                 |
| `core/query/src/main/kotlin/org/dr460nf1r3/dragoneye/core/query/lezer/Tokenizer.kt`      | `src/parse.ts`, `src/token.ts` |

## uPlot, MIT

The files come from [uPlot 1.6.32](https://github.com/leeoniya/uPlot/tree/1.6.32).

| File                                                                                          | Upstream file                |
| --------------------------------------------------------------------------------------------- | ---------------------------- |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/draw/SeriesBars.kt`           | `src/paths/bars.js`          |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/LinearAxis.kt`           | `src/uPlot.js`               |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/LinearRange.kt`          | `src/uPlot.js`               |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/LogAxis.kt`              | `src/uPlot.js`               |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/MonotoneSlopes.kt`       | `src/paths/monotoneCubic.js` |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/SymmetricLogAxis.kt`     | `src/utils.js`               |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/TimeAxis.kt`             | `src/opts.js`                |
| `core/chart/src/main/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/TimeStep.kt`             | `src/opts.js`                |
| `core/chart/src/test/kotlin/org/dr460nf1r3/dragoneye/core/chart/math/SymmetricLogAxisTest.kt` | `test/asinh.mjs`             |

The licence of uPlot:

```
Copyright (c) 2022 Leon Sorokin

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in
all copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN
THE SOFTWARE.
```

## Material Symbols, Apache-2.0

The icons are from [Material Symbols](https://github.com/google/material-design-icons)
of Google, in the rounded style, or from the older set Material Icons in the same
repository. They were converted to vector drawables. The text
of the licence is at <https://www.apache.org/licenses/LICENSE-2.0.txt>.

- `app/src/main/res/drawable/app_alert.xml`
- `app/src/main/res/drawable/app_dashboard.xml`
- `app/src/main/res/drawable/app_lock.xml`
- `app/src/main/res/drawable/app_query.xml`
- `core/chart/src/main/res/drawable/chart_time.xml`
- `core/ui/src/main/res/drawable/ui_add.xml`
- `core/ui/src/main/res/drawable/ui_arrow_back.xml`
- `core/ui/src/main/res/drawable/ui_check.xml`
- `core/ui/src/main/res/drawable/ui_close.xml`
- `core/ui/src/main/res/drawable/ui_exclamation.xml`
- `core/ui/src/main/res/drawable/ui_info.xml`
- `core/ui/src/main/res/drawable/ui_minus.xml`
- `core/ui/src/main/res/drawable/ui_more.xml`
- `feature/alerts/src/main/res/drawable/alerts_add.xml`
- `feature/alerts/src/main/res/drawable/alerts_browser.xml`
- `feature/alerts/src/main/res/drawable/alerts_check.xml`
- `feature/alerts/src/main/res/drawable/alerts_clear.xml`
- `feature/alerts/src/main/res/drawable/alerts_expand.xml`
- `feature/alerts/src/main/res/drawable/alerts_filter.xml`
- `feature/alerts/src/main/res/drawable/alerts_history.xml`
- `feature/alerts/src/main/res/drawable/alerts_silence.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_browser.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_check.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_clear.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_console.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_dashboard.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_expand.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_info.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_refresh.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_reset_zoom.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_search.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_settings.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_snapshot.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_star.xml`
- `feature/dashboards/src/main/res/drawable/dashboards_star_filled.xml`
- `feature/history/src/main/res/drawable/history_add.xml`
- `feature/history/src/main/res/drawable/history_remove.xml`
- `feature/query/src/main/res/drawable/console_collapse.xml`
- `feature/query/src/main/res/drawable/console_expand.xml`
- `feature/query/src/main/res/drawable/console_log.xml`
- `feature/query/src/main/res/drawable/console_run.xml`
- `feature/query/src/main/res/drawable/console_save.xml`
- `feature/query/src/main/res/drawable/console_stop.xml`
- `feature/query/src/main/res/drawable/listing_check.xml`
- `feature/query/src/main/res/drawable/listing_clear.xml`
- `feature/query/src/main/res/drawable/listing_search.xml`
- `feature/query/src/main/res/drawable/query_log_delete.xml`
- `feature/query/src/main/res/drawable/query_log_graph.xml`
- `feature/query/src/main/res/drawable/query_log_table.xml`
- `feature/query/src/main/res/drawable/targets_expand.xml`
- `feature/settings/src/main/res/drawable/settings_collapse.xml`
- `feature/settings/src/main/res/drawable/settings_delete.xml`
- `feature/settings/src/main/res/drawable/settings_edit.xml`
- `feature/settings/src/main/res/drawable/settings_expand.xml`
- `feature/settings/src/main/res/drawable/settings_hide.xml`
- `feature/settings/src/main/res/drawable/settings_lock.xml`
- `feature/settings/src/main/res/drawable/settings_notifications.xml`
- `feature/settings/src/main/res/drawable/settings_show.xml`
- `feature/silences/src/main/res/drawable/silences_add.xml`
- `feature/silences/src/main/res/drawable/silences_check.xml`
- `feature/silences/src/main/res/drawable/silences_choose.xml`
- `feature/silences/src/main/res/drawable/silences_remove.xml`

## Drawings of DragonEye

These drawables were drawn for this project and are not from an icon set.

| File                                                             | Content                              |
| ---------------------------------------------------------------- | ------------------------------------ |
| `app/src/main/res/drawable/ic_launcher_background.xml`           | Background of the launcher icon      |
| `app/src/main/res/drawable/ic_launcher_foreground.xml`           | Eye of the launcher icon             |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml`           | Eye of the themed launcher icon      |
| `app/src/main/res/drawable/splash_eye.xml`                       | Animated eye at the start of the app |
| `push/notifications/src/main/res/drawable/notifications_eye.xml` | Eye in the status bar                |
