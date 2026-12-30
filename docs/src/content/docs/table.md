---
title: Table
---

A table shows the rows of a result. If the panel has several results, the names above the
table switch between them. In a dashboard the table is only for reading. Tap the panel to
open it in full screen, and tap a row there to see all its values in full length.

![A table in full screen with a line for the load of each host](images/table/lines.png)

If a table is wider than the screen, the app shortens long texts, so that the columns with
numbers and bars stay visible. If the columns still do not fit, all of them keep their
width. Swipe the table to the side to see the others. It fades at the edge where it
continues.

## Lines in cells

A cell can have the course of a series. This is the result of the transformation _Time
series to table_. The number next to the line is the last value of the series, or the one
that the transformation calculates. The sheet of the row shows the same line in a larger
size.

If the cell type of the column is _Auto_ or _Sparkline_, the app draws the line. Its colour
comes from the number, for example from a threshold, or else from the column. A row without
a series has the text for missing values that is set in the panel.

## Tables in rows

After the transformation _Group to nested tables_, each row has a table of its own. An
arrow at the start of the row shows this. Tap the row in full screen. The sheet has the
values of the row at the top and its table below them.

![A table in full screen with an arrow at the start of each row](images/table/disks.png)

![The sheet of a row with the values of the host and the table of its disks](images/table/row.png)

## Links

A value with a data link is underlined, and with the cell type _Data links_ the cell shows
the titles of the links. To open a link, tap the row in full screen and then the button
with the title of the link.

A link to a dashboard of the same Grafana opens in the app. Any other link opens in the
browser after the app showed the whole address. See [Links](dashboards.md#links). If the
address is not a web page, for example one that starts with `javascript:`, the button is
disabled and has the reason below the title. The same applies if the address is empty after
the values of the row are filled in. If a link was made for a data source, for example to
_Explore_, it has no address and is left out.

The title and the address can have the variables of the dashboard and these values:

- `${__value.raw}`, `${__value.numeric}`, `${__value.text}`, `${__value.time}` and `${__value}`
- `${__data.fields.name}`, `${__data.fields["name"]}` and `${__data.fields[0]}`, also with
  `.text` or `.numeric` after them, `${__data.name}` and `${__data.refId}`
- `${__field.name}`, `${__field.displayName}`, `${__field.labels.name}` and `${__series.name}`

`${__value.time}` is the first time of the row in milliseconds.

## Options and cell types

| Setting in Grafana                                        | Support in the app                                                |
| --------------------------------------------------------- | ----------------------------------------------------------------- |
| Show table header, sort order, cell height, footer        | Supported                                                         |
| Column width, minimum width, alignment, wrap text         | Supported                                                         |
| Hidden columns and headers                                | Supported                                                         |
| Cell types: colored text, colored background, gauge, pill | Supported                                                         |
| Cell type: sparkline                                      | Supported, with _Hide value_. The options of the line are ignored |
| Cell type: data links                                     | Supported                                                         |
| Cell types: image, JSON view, Markdown + HTML, actions    | The cell shows the value as text. The app never runs an action    |
| Nested tables: show headers, expand all rows              | Ignored. The table is in the sheet of the row and has its header  |
| Column filter, pagination, sort by a tap on a column      | Ignored                                                           |
| Frozen columns, row numbers, stripes, maximum row height  | Ignored                                                           |

The settings of the fields apply as in [all panels](dashboards.md#supported-panels), also in
the tables of the rows.

If a table has more than 200 columns, the ones after them have a fixed width unless the
panel sets one for them.
