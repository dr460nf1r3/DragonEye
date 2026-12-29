---
title: Data of a panel
---

A panel in Grafana can change the answers of its queries before it draws them, it
can use the answers of another panel, and it can query something other than
Prometheus. The app does the same steps on the phone, so the values are the same as
in Grafana.

## Transformations

The transformations of a panel run in the order in which Grafana has them. A
transformation that is disabled in Grafana does not run. If a transformation only
applies to some of the queries, the app does the same. Variables in its options are
replaced.

| Group           | Transformations                                                                                                                                                                                                                                                                                 |
| --------------- | ----------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Fields          | Organize fields by name, rename fields by regex, filter fields by name, filter data by query refId, convert field type, format time, format string, labels to fields, extract fields                                                                                                            |
| Rows            | Filter data by values, sort by, limit, merge series, concatenate fields, join by field, join by labels, series to rows, transpose, rows to fields, partition by values, prepare time series, [time series to table](table.md#lines-in-cells), [group to nested tables](table.md#tables-in-rows) |
| Calculated data | Reduce, group by, grouping to matrix, add field from calculation, histogram, create heatmap, trendline, config from query results                                                                                                                                                               |

If a panel has a transformation that is not in this table, for example _Spatial
operations_, the app applies none of the transformations of this panel. It shows the
data as the queries gave it, with a notice above the panel that names the
transformation. Otherwise the panel could look correct and have wrong values.

![A table in full screen with a notice that names a transformation that the app does not have](images/panel-data/notice.png)

Some results are different from Grafana:

- The names of months in the patterns of _Format time_ and _Convert field type_ are
  the English ones.
- _Convert field type_ gives no value for a time without a year and for a time
  such as `now-1h`.
- _Format string_ and the template of _Add field from calculation_ only know the
  units none, string, percent (0-100) and percent (0.0-1.0). Another unit gives an
  error.
- The sum of a text field has no value. In Grafana it is 0.
- Exemplars are left out.

If a transformation fails, the panel shows _Transformation failed_ with the reason.
This also happens if the result has more than 5,000 columns or 5,000,000 cells. If it
has more than 200,000 rows, the panel says so. In both cases, choose a shorter time
range, because the phone does not have the memory for such a result.

## Data of another panel

A panel with the data source _Dashboard_ shows the data of another panel of the same
dashboard. If _Transformations_ is enabled for it in Grafana, it gets the data after
the transformations of the other panel. The app sends the queries one time, even if
several panels use them. _AdHoc Filters_ of this data source are not supported.

If the other panel does not exist, or if two panels use the data of each other, the
panel shows an error.

## Other data sources

A query of a data source other than Prometheus goes to Grafana as it is saved in the
dashboard, with the variables replaced. The app does not know how each data source
writes several values, so it only replaces such a variable if the query says how, for
example `${host:csv}` or `${host:sqlstring}`. Without this, the panel shows the name
of the variable and no data. Choose one value, or add the format to the query in
Grafana.

Some data sources do a part of their work in the browser. A panel with such a query
shows an error or no data, for example _Raw Frames_ of the data source TestData.

## Colours of a value

If the colour scheme of a field is a continuous one, for example _Green-Yellow-Red_, each
value gets its colour from its place between the minimum and the maximum of the field.
If the field has no minimum or maximum, the app uses the lowest or the highest value
of the panel.

The app does not use the exact colours of Grafana. It keeps the hues of the scheme and
changes the lightness with the value, so the order is also visible without
the colours. In a light theme a higher value is darker, and in a dark theme it is lighter. A
scheme with a middle, for example _Blue-Yellow-Red_, is strongest at both ends.

## Regular expressions

A dashboard can have regular expressions in its variables, overrides, value mappings and
transformations. They have the same meaning as in Grafana, which uses the rules of
JavaScript. This includes look-around, for example `(?!test)`, and references to a
group.

The app does not use an expression in these cases:

- It is not valid. For example, `(?i)web` is not valid in JavaScript. Use the flag `i`
  after the last slash instead: `/web/i`.
- It needs too many steps for the texts of the panel. This can happen when repetitions are inside of each
  other, for example `(x+x+)+y`. Grafana can stop to react with such an expression.
- It has two groups with the same name, or flags inside of a group such as `(?i:web)`.
  Some browsers know these forms, but the app does not.

If an override or a value mapping has such an expression, the panel shows a notice with the
expression, and the data without this override or mapping. If an XY chart selects a field with one,
the notice is the same and the expression finds no field. If a transformation has one, the
panel shows an error and no data. A variable keeps the value that it has, and its button
gets a mark. Tap the button to see the cause. A widget with such a panel shows
_Cannot show this panel_ and no value.

![The values of a variable with a message about its regular expression, which takes too long](images/panel-data/refused-expression.png)

An expression with the flag `g` in an override can find more fields than in Grafana. Grafana
skips some fields with this flag. An override does not need it.

## Panels without a drawing

If the app cannot draw a panel, it shows the type of the panel and the reason. The
reason is one of these:

- The type comes from a plugin that is not a part of Grafana.
- The type needs the browser, for example _Live_.
- The library panel of the dashboard does not exist.
- The panel was saved by an old version of Grafana. Open the dashboard in Grafana and
  save it.
- The panel has a calculation that the app does not know.
- This version of the app has no drawing for the type. This applies to the annotations list (`annolist`), and
  to the logs table (`logstable`), a type in development that Grafana 13.4 does not offer in its list of panels.
  Use a logs panel or a table instead.

Tap the panel to open it in full screen, and then tap _Open in Grafana_. The panel
opens in the browser with the time range and the variables of the app. The browser does
not use the login of the app.

![A panel of an external plugin in full screen, with the reason and the button to open it in Grafana](images/panel-data/without-drawing.png)
