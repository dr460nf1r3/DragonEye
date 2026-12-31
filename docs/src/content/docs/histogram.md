---
title: Histogram
---

A histogram shows how the values of a panel spread. The horizontal axis has the buckets,
and the height of a bar is the number of values in its bucket.

![A histogram in full screen, with the durations of the requests of two services in amber and light blue bars](images/histogram/full-screen.png)

If the query returns series, the app counts their values. If the query already returns
buckets, e.g. a Prometheus query with the format _Heatmap_ or a native histogram, the app
draws those buckets and shows the sum of each one over the time of the dashboard.

In full screen, tap a bar to see the limits of its bucket and the count of each series. A
bucket without values has the count 0. You can zoom in and move the axis of the buckets.
This does not change the time of the dashboard, and the vertical axis keeps its range so
that the heights stay comparable. See
[Full-screen panel](dashboards.md#full-screen-panel) for the gestures and the keys.

Buckets with the same size are on a linear axis. Buckets that grow, such as those of a
native histogram, are on a logarithmic axis. If one of these buckets goes to zero or to
infinity, all buckets get the same width instead.

If a panel would have more than 2,000 buckets, it shows a message instead of the bars. Set
a larger _Bucket size_ in the options of the panel in Grafana.

## Options

The following options work: bucket count, bucket size, bucket offset, _Combine series_,
stacking (normal and 100%), line width, fill opacity, unit, decimals, minimum and maximum
of the buckets, colours, and the legend with calculations. The calculations use the values
of the series. If the query returns buckets, or if _Combine series_ is on, they use the
counts.

Data links work in full screen. Tap a bar, and then tap its count below the chart.

The following is ignored or different:

- Gradients, the options of the tooltip and annotations are ignored.
- The label, the placement, the scale and the soft limits of the vertical axis are ignored.
- Grafana draws no thresholds in a histogram, so the app does not draw them either.
- An offset can move the first bucket below the lowest value. The app shows this bucket
  completely, but Grafana cuts it.
- The legend in a dashboard has at most 6 items. In a table it has at most 3 rows.
