---
title: Pie chart
---

A pie chart shows the share of each value in a sum. The app draws a pie or a donut, as
the panel is set in Grafana.

![A donut in full screen with the percent of each service in its slice, and a list of the services with their values below it](images/pie-chart/donut.png)

In a dashboard, the legend is below the chart. It has as many rows as the panel has space
for, and then the number of the other values. If the panel is wide enough, the legend is
at the side.

Tap the panel to open it in full screen. To read a value, tap its slice or its row in the
list. The line above the list then has the name, the value and the percent, and a donut
also shows the value in its centre. A second tap on the row ends the selection, and so
does a tap beside the slices. If a slice is too thin for a finger, use the list.

If the thresholds give a slice its colour, the slice and its row in the list also have a mark
for the state. The text and the mark of a slice are only shown if they fit into the slice.
The legend also has the value or the percent if the panel shows them in the slices.

## Values without a slice

A percent is the share in the sum of the visible slices.

- A value below zero has no slice, because it is not a part of a sum. The panel names
  it above the chart, and the list still has its value.
- A field that is hidden from the visualization has no slice and no row.
- If all values are zero, the chart is an empty grey ring or circle.

If the panel has the option _Calculate_, each series has a slice, and the limit does not
apply. With _All values_, a panel shows at most 25 values. If the panel has its own limit, the
app uses it. A chart has at most 1000 slices, and a line above it has the number of
the values that are missing. The values after a limit are not a part of the sum.

## Options

| Option in Grafana                | In the app                                                               |
| -------------------------------- | ------------------------------------------------------------------------ |
| Show, Calculation, Limit, Fields | Supported. If there are several calculations, the first one is used      |
| Pie chart type, Slice sorting    | Supported                                                                |
| Labels                           | Name, value and percent, in this order                                   |
| Legend visibility, limit, values | Supported                                                                |
| Legend mode, placement, width    | Ignored. The legend is always a list                                     |
| Tooltip                          | Ignored. A tap selects one slice                                         |
| Colour scheme _Gradient_         | Ignored. The slices have the colours of the palette                      |
| Data links                       | Supported in full screen, with a button in the row of the selected slice |

Unit, decimals, thresholds, value mappings and overrides work as in
[all panels](dashboards.md#supported-panels). The decimals also apply to the percent.
