---
title: Trend and XY charts
---

These panels draw one value against another one. A trend panel looks like a time
series, but its horizontal axis is a field with numbers, for example the speed of an
engine. An XY chart draws a point for each row of the result.

![A trend panel in full screen with the torque and the power of an engine at each speed. The cursor is at 3500 rpm, and the values at this speed are below the chart](images/value-charts/trend.png)

## Zoom and cursor

Open the panel in full screen to zoom it. Zoom with two fingers, move the chart with
one finger, and tap the chart to see the values at the nearest number. The keys and
the actions for a screen reader are the ones of a time series, see
[Dashboards](dashboards.md#full-screen-panel).

The zoom only changes the view. The app does not load new data for it, and the time
range of the dashboard stays the same, so _Reset zoom_ and _Use for dashboard_ are not
there. To see the whole chart again, zoom out.

Without a cursor, the list below the chart only has the names, because a number axis
has no last value.

In an XY chart, the cursor is on a point. Tap near a point to select it. The list below
the chart then has all fields of this row, also the ones that the chart does not draw.
A tap on a place without a point removes the selection.

## Trend

The _X field_ of the panel is the horizontal axis. Without one, the app takes the
first field with numbers, as Grafana does. The other fields with numbers are the
series.

If the panel cannot be drawn, it says why:

- _The queries give several results_: a trend shows one table. Add the transformation
  _Join by field_ to the panel in Grafana.
- _The result has no field_, followed by the name: the _X field_ is not in the result, for
  example because a transformation has renamed it.
- _The values of the horizontal axis must rise_: sort the result by the _X field_, for
  example with the transformation _Sort by_.

These options of the panel have no effect in the app: the tooltip, the gradients, the
line style, the width of an axis and the border of an axis. A horizontal axis with the scale
_Symlog_ is drawn as a linear one. On a logarithmic axis, _Connect null values_ with a
threshold connects all values, and _Disconnect values_ with a threshold has no effect.

## XY chart

![An XY chart in full screen with the temperature of rooms against the people in them. A larger point is a larger room, and a stronger colour is more noise. A point has a ring, and its values are below the chart](images/value-charts/xy-chart.png)

With the _Series mapping_ _Auto_, the first field with numbers is the horizontal axis, and
each other one is a series. With _Manual_, the panel has the series of the dashboard.
Panels that were saved by Grafana 10 work as well.

The size and the colour of a point can come from a field. If all values of the size field
are equal, the points have the fixed size of the panel.

If a value mapping of the colour field has a colour, the thresholds of this field have no
effect. A point whose value has no mapping is grey.

The chart shows at most 20,000 points. If the result has more, the app leaves out points at
regular distances, and a notice above the chart says how many it shows. The number and the
ranges that a screen reader reads are the ones of all points. To see each point, use a
shorter time range or a filter in the query.

A point without a number on one of the axes is not drawn. The same applies to zero and
negative numbers on a logarithmic axis.

Series with the same unit share one vertical axis. To give a series an axis of its own, set
another unit for its field.

If an axis has no label in Grafana, the app uses the name of its field. This title is not
there if the panel is too small for the whole text.

These options of the panel have no effect in the app: the tooltip, the width of an axis
and the border of an axis.
