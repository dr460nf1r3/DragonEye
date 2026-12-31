---
title: Logs tables
---

A logs table panel shows the log lines of a Loki data source with one row for each line. The profile must have a Loki
data source, as for a [logs panel](dashboards.md#logs-panel).

![A logs table in full screen. Each row has the time, the level in a coloured pill and the start of the line](images/logs-table/logs-table.png)

If no fields are chosen in the panel, the columns are the time, the level and the text of the line. The level comes from
the label `detected_level`, or else from `level`. If the lines have neither of them, the table has no column for it.

Swipe the table to the side to see the columns that do not fit. Tap the panel to open it in full screen, and tap a row
there to see the whole line with all its labels. If the option _Enable log details_ is off, the row opens with only the
values of its columns.

In full screen you can sort the lines by a column and search in them. See [Sort and filter](table.md#sort-and-filter).

## Options

| Setting in Grafana                                  | Support in the app                                                    |
| --------------------------------------------------- | --------------------------------------------------------------------- |
| Fields (`displayedFields`)                          | Supported, for the columns of the result and for each label of a line |
| Order (`sortOrder`), sort of the table (`sortBy`)   | Supported. The sort of the table wins                                 |
| Wrap text                                           | Supported. A row has only the first lines of a long text              |
| Enable log details                                  | Supported                                                             |
| Show table header, cell height, frame of the result | Supported. If the frame does not exist, the first one is shown        |
| Options and overrides of the fields                 | Supported, as in a [table](table.md#options-and-cell-types)           |
| OpenTelemetry attributes in one column              | The column is left out. Choose single labels instead                  |
| Controls, field selector, download, link to a line  | Ignored                                                               |
| Column filter                                       | Supported in full screen, as in a [table](table.md#sort-and-filter)   |
| Filter by a value in the details, their width       | Ignored                                                               |

A field that no line has is left out. If no chosen field is left, the panel says _No log lines_.

## Limits

- The table shows the lines of one query, as in Grafana. If the panel has more queries, use a logs panel to see all of
  them together.
- A long line ends with an ellipsis, unless the text wraps or the panel sets a larger column width. A cell never has more
  than the first 1,000 characters, and the search only reads these. The details have the whole line.
- If the log details are enabled, the data links of a value cannot be opened. Turn off _Enable log details_ in the panel
  to get them in the values of the row.
- The time in the column has the unit that is set for the field. The details show it with milliseconds.
- The app never saves log lines, so a dashboard without a connection shows _Only metrics are saved_ in place of the
  table.

As of Grafana 13.4, the type is in development and is not in the list of panels. A panel of this type can still be in the
JSON of a dashboard.
