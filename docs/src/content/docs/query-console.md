---
title: Query console
---

The console runs a PromQL query against the Prometheus of the active profile. The
query goes through Grafana, so it needs no other login than the dashboards. To open it,
tap _Query_ in the navigation.

Write the query into the field at the top and tap _Run_. The action key of the
keyboard also runs it. While the query runs, the button changes to _Stop_, which
ends the request and keeps the last result.

The console also opens from a query of the [history](query-history.md), from a rule,
from an alert and from a panel in full screen. The query then runs at once.

The menu at the end of the top bar opens the
[targets and the rules](targets-and-rules.md), the [stack health](stack-health.md) and
the settings.

## Suggestions

While you type, a list below the cursor offers what fits there: metrics, functions,
labels, label values, durations and keywords. Tap an entry to put it into the query.
After the name of a label, the list continues with the values of this label. In an
empty field, it has your last queries. The app asks the stack for the names when you stop
typing for a quarter of a second.

![The list of suggestions below the word node, with metrics, a function, a label, a label value and a last query](images/query-console/suggestions.png)

The mark in front of an entry is its kind:

| Mark | Kind        |
| ---- | ----------- |
| `M`  | Metric      |
| `F`  | Function    |
| `L`  | Label       |
| `V`  | Label value |
| `D`  | Duration    |
| `K`  | Keyword     |
| `H`  | Last query  |

A word with fewer than three letters does not give metrics. To get them anyway, tap
the arrow in the field. The same arrow closes the list, and so does the gesture for back.

The stack gives up to 1000 names for each request. If you do not see a metric, type
more of its name. The list only has names with samples in the chosen period.

The editor closes brackets and quotes, because the suggestions need a complete
selector. If you type the closing bracket yourself, the cursor steps over it.

## Table and graph

_Table_ shows one row for each series, with the value in the first column. Swipe the
table to the side to see all labels.

_Graph_ shows the values of a period. The button below the view shows the period, which
is the last hour by default. Tap it to choose another one, in the same way as the time
range of a [dashboard](dashboards.md#time-range-and-refresh). All times are in the time
zone of the phone.

A table has the values at the end of the period, which is usually now. If the period of
a graph or of a link ends earlier, the table has a button for the period too.

![The graph of a query with two series and the button for the period](images/query-console/graph.png)

If you change the view or the period after a run, the query runs again. This does not
happen if you changed the text in the meantime, as it may not be complete.

The step of a graph depends on the period and on the width of the screen, as on a
dashboard. You can also use the variables `$__interval`, `$__rate_interval` and
`$__range`. The variables of a dashboard are not available here.

## Keyboard

With a hardware keyboard, the following keys are available:

| Key          | Action                                                   |
| ------------ | -------------------------------------------------------- |
| `Ctrl+Enter` | Run the query                                            |
| `Down`, `Up` | Choose an entry of the list                              |
| `Tab`        | Take the chosen entry, or the first one                  |
| `Enter`      | Take the chosen entry. Without one, it starts a new line |
| `Esc`        | Close the list                                           |

## Save a query

To save the query with a name, tap the bookmark in the top bar. If a query with this
name exists, the app asks before it replaces the old one. The saved query has the
expression and the view, but not the period.

Each run is written into the history while you are signed in, also if the query fails. The clock in the top
bar opens the history and the saved queries. Each profile has its own. If the session
ends, [the history and the text in the console are deleted](query-history.md#without-a-session).

## Problems

If Prometheus refuses the query, its message is on the screen, for example
`parse error: unclosed left parenthesis`. A result from before stays below the
message. If it belongs to another query, that query is written above it.

![The query sum( with the message of Prometheus about an unclosed left parenthesis](images/query-console/error.png)

If the list has the line _No names_, the stack did not answer. The functions are still
there, and the rest of the line has the reason.

_No data_ means that the query is valid but matches no series. Check the names and the
labels, or choose a longer period for a graph.
