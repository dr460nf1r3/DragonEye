---
title: Candlestick charts
---

A candlestick panel draws the open, high, low and close value of each period as one candle, and the volume as a bar
below it.

![A candlestick panel in full screen. Rising candles are green outlines, falling ones are filled and red, and the bars of the volume are at the bottom. The cursor is on one candle, and its five values are below the chart](images/candlestick/candlestick.png)

The thick part of a candle goes from the open to the close value, and the thin lines go to the highest and the lowest
one. A rising candle is an outline and a falling one is filled, so you can also tell them apart without the colours. If
the panel uses OHLC bars, the tick on the left is the open value and the tick on the right is the close value.

If there is not enough space for a body, the app draws OHLC bars instead of candles. When the chart shows more than 1,000
periods, several neighbours become one candle. Zoom in to see each period.

Zoom, cursor and the actions for a screen reader are the ones of a time series, see
[Dashboards](dashboards.md#full-screen-panel). The list below the chart shows the values at the cursor.

## Fields

The app finds the fields by the names that the panel sets. For a field that the panel does not name, it looks for the
usual names, such as `open`, `o` or `Open`. Fields that the result does not have are replaced as in Grafana:

- Without a close value, the next open value is used.
- Without an open value, the close value before it is used.
- Without a high or a low value, the open value is used.

If the panel names a close field that is not in the result, there are no candles.

If the result has no field with times, the panel says so. A query that returns the time as text needs the transformation
_Convert field type_ in Grafana.

The fields of the candles and the volume are not in the legend. With _Include additional fields_, the other fields with
numbers are lines in the chart and entries of the legend.

These options of the panel have no effect in the app: the tooltip, the annotations, and the line options of the price
fields.
