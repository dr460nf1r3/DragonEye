---
title: Bar chart
---

A bar chart shows the numbers of each category, for example of each host or of each day.
The categories come from the first text field of the result, or else from the first time
field. If _X Axis_ names a field in Grafana, the app uses that one.

![A bar chart in full screen with two bars for each service, and the list for the values of the selected service below it](images/bar-chart/bars.png)

Tap the panel to open it in full screen, and tap a group of bars to read its values below
the chart. If the bars go up and there are more categories than fit, drag the chart to the
side to see the others, and use two fingers to zoom. The keys and the actions of the
[time series](dashboards.md#full-screen-panel) are available here too.

## Direction of the bars

With the orientation _Auto_, Grafana draws horizontal bars if the panel is higher than it
is wide. The app also does this if the names of the categories do not fit below the bars,
which is often the case on a phone. Bars for times always go up.

![A bar chart in full screen with a row for each host, and a threshold line at 80 percent](images/bar-chart/rows.png)

A bar is at least 16 dp thick, and in full screen each row is high enough for a finger. If
there are more categories than fit, a dashboard shows the first ones and the number of the
others. For times, it shows the last ones. In full screen, the rows scroll.

A long name is cut in the middle, so that its end is still visible. The full name is above
the values if you select the category. A chart has at most 10,000 categories, and a line
below it has the number of the ones that are missing.

## Values

- If the thresholds give a bar its colour, the bar also has a mark for the state, the same as in
  the other panels. The mark is not drawn if the bar has no space for it.
- A stack has the positive values above zero and the negative ones below it.
- With the stacking _100%_, a bar shows its percent of the stack. The list below the chart
  also has the value.
- The value of a bar is only drawn if there is space for it. With _Show values_ set to
  _Always_, the bars are wide enough for their values, so fewer of them fit.
- If the result has several frames, they are joined by their time. Without a time, only the
  first frame is shown.

If the data has no text and no time, or if it has no number, the panel shows a message
instead of a chart. To use a number for the categories, set _X Axis_ of the panel to the
field with the number.

## Options

The second column names each difference to Grafana.

| Option in Grafana                                               | In the app                                                                                                  |
| --------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------- |
| X Axis, Orientation                                             | Supported, with the difference for _Auto_ above                                                             |
| Stacking, Show values, Group width, Bar width, Bar radius       | Supported                                                                                                   |
| Color by field                                                  | Supported                                                                                                   |
| Bar label max length                                            | Supported if the labels have an angle, as in Grafana                                                        |
| Bar labels minimum spacing                                      | Supported for bars that go up                                                                               |
| Rotate x-axis tick labels                                       | Ignored. The labels are always horizontal                                                                   |
| Line width, Fill opacity, Thresholds                            | Supported                                                                                                   |
| Axis: label, placement, limits, soft limits, scale              | Supported. For horizontal bars, only the first axis has labels                                              |
| Axis of the _X Axis_ field: label, placement                    | The label is supported, and the placement _Hidden_ also hides the names                                     |
| Axis: width, grid lines, border, colour                         | Ignored                                                                                                     |
| Legend: visibility, mode, values                                | Supported. The items for thresholds are shown in a list, but not in a table. Those for mappings are ignored |
| Gradient mode, Tooltip, Highlight full area on hover, Text size | Ignored                                                                                                     |
| Data links                                                      | Supported in full screen, for the values of the selected group                                              |

Unit, decimals, value mappings and overrides work as in
[all panels](dashboards.md#supported-panels).
