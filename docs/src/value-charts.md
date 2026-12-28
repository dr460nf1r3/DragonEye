# Trend panels

A trend panel draws one value against another one, for example the power of an
engine against its speed. It looks like a time series, but the horizontal axis is a
field with numbers.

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
