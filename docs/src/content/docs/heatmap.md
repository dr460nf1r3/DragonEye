---
title: Heatmap
---

A heatmap shows how the values of a panel spread over time. Each column is a time, each
row is a bucket, and the colour of a cell is the number of values in the bucket.

![A heatmap in full screen, with the durations of requests in orange cells and the limits and the count of one cell below](images/heatmap/full-screen.png)

The buckets can come from three sources:

- A query with the format _Heatmap_, which returns one series for each bucket of a classic
  histogram.
- A native histogram of Prometheus. If the query returns more than one of them, the panel
  shows the first one and a notice, as Grafana does.
- Any series, if _Calculate from data_ is on in Grafana. The app then counts the values.

In full screen, tap a cell to see its time, the limits of its bucket and its count. A frame
marks the cell, and a line in the colour bar shows where the count is between the lowest
and the highest one. The keys and TalkBack move from column to column and select the
fullest bucket of each one. You can zoom in and move the time. The axis of the buckets
always shows all buckets. See [Full-screen panel](dashboards.md#full-screen-panel) for the
gestures and the keys.

The app asks for at most one column per 4 dp of the screen, which is about 80 columns on a
phone. A column then covers a longer time than in the browser. Zoom in to get shorter
columns.

If the panel says that there are too many buckets, the result has more than 2,000 columns.
Set a longer _Min interval_ in the query options, or a larger bucket size for the X axis.

## Options

The following options work: size and number of the calculated buckets, linear, logarithmic
and symmetric logarithmic scale, tick alignment (_Auto_, _Top (LE)_, _Middle_, _Bottom
(GE)_), unit, decimals, minimum, maximum, _Reverse_ and placement of the Y axis, colour
scheme or opacity with exponent, steps, limits and _Reverse_, _Hide cells with values_,
cell gap, unit and decimals of the counts, and the legend.

Data links work in full screen if the query returns buckets. Tap a cell, and then tap its
count below the chart. As in Grafana, the cells of a native histogram and the cells that
the panel calculates have no links.

The following is ignored or different:

- Exemplars, the histogram in the tooltip, the other options of the tooltip and
  annotations are ignored.
- The label and the width of the Y axis are ignored.
- Grafana 13.4 does not show values in the cells, so the app does not show them either.
- The colours come from the theme of the app. The highest count has the strongest
  contrast to the background, unless _Reverse_ is on. A cell with a low count is always
  visible. In Grafana, the lowest opacity is zero, so such a cell looks like an empty one.
- The gap between two cells is at most a quarter of a cell.
