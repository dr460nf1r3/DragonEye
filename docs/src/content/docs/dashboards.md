---
title: Dashboards
---

The app shows the dashboards of the Grafana server in the active profile. If
there is no profile, add one first, as described in
[Profiles and login](profiles.md).

The app only reads dashboards. To add or change a dashboard, use Grafana. The app
changes two things in Grafana: the star of a dashboard and your own
[annotations](#annotations-and-alerts).

## Dashboard list

The list contains every dashboard that your Grafana account can see. The starred
dashboards are at the top. Below them are the dashboards that you opened last, the
dashboards without a folder, and then all folders by name. A starred dashboard is also in its folder.

![The dashboard list with three starred dashboards at the top, four recent ones and the folders below them](images/dashboards/list.png)

- To find a dashboard, enter one or more words in the search field. A dashboard
  matches if each word is in its title, its folder or one of its tags.
- To star a dashboard or to remove the star, tap the star. If Grafana refuses the
  change, the star goes back and the app shows the error.
- To load the list again, pull it down.

_Recent_ has up to four dashboards without a star, the newest one first, with the time when
you had them open. It does not matter if you opened the dashboard in the list or with a link, a
[widget or a shortcut](home-screen.md). A dashboard that was deleted in Grafana, or that your
account cannot see any more, is not in this section. To empty it, tap _Clear_.

Each profile has its own recent dashboards. They are encrypted on the phone, and Grafana does
not get them. A sign-out deletes them.

On a wide screen, the dashboard opens next to the list.

If the session has ended, the app shows _Sign in_ instead of the list.

## Dashboard

On a phone, the panels are in one column, in the order in which Grafana has them
from left to right and from top to bottom. A wider screen shows two columns, or
the grid of Grafana. The app makes low charts higher and limits the height of
tables on a phone, so the heights are not the same as in Grafana.

Two stat panels with one number each are next to each other if they follow each other
in the dashboard. With a very large font, each of them has its own row.

![A dashboard on a phone with two numbers in each row. A warning and a critical value have a coloured card and a mark](images/dashboards/numbers.png)

A card with a warning or a critical value has the colour of this state and a mark. If the
colour mode of the panel in Grafana is _Background_, the card always has the colour of its
value. If it is _None_, the card has no colour and no mark. If the query returns several
values, the card lists them, and its last line has the number of the ones without space.
Open the panel in full screen to see them all.

![A dashboard on a phone, with the button of the variables and the button of the links above the panels, and the toolbar at the bottom](images/dashboards/dashboard.png)

The same dashboard on a wide screen has the grid of Grafana:

![The same dashboard on a tablet, with two panels in each row](images/dashboards/dashboard-wide.png)

Tap the title of a row to show or hide its panels. Tap a panel to open it in full
screen.

The app only queries the panels that are on the screen, so a panel starts to load
when you scroll to it.

If a table, a logs panel or a text has more lines than its panel can show, a swipe in it
moves only these lines. To move the dashboard, swipe on the title of the panel or beside
it. If the panel fills most of the screen, you can also swipe again at the end of its lines.

### Time range and refresh

The toolbar at the bottom shows the time range. Tap it to choose another one.
_Quick_ has the ranges of the time picker in Grafana. _Absolute_ takes a start and
an end, in the time zone that is shown below them.

The start of the week and the first month of the fiscal year come from the settings
of the dashboard. If the dashboard has no start of the week, the app uses the one
of the language of the phone.

All times are in the time zone of the dashboard. A panel with its own time zone
uses that one. If the dashboard uses the browser time, or if the phone does not
know the time zone, the app uses the time zone of the phone. After you change the
time zone of the phone, a dashboard that is already open uses the new one after the
next refresh.

The round arrow loads all visible panels again. The button next to it sets the
refresh interval, from 5 seconds to 1 day, or _Off_. The app only refreshes while
the dashboard is on the screen.

The time range and the refresh interval start with what is saved in the dashboard.
Your changes are not saved in Grafana, and they are gone after you leave the
dashboard. The app keeps the values of the variables. See
[Dashboard variables](variables.md#kept-values).

### Variables and tabs

The button above the panels shows a value and opens the list of all variables. See
[Dashboard variables](variables.md) for their values, the filters and the repeated
panels.

If the dashboard has tabs, the app shows them below the variables. A tab or a row can
have its own variables. Their button is then below its title. The app only queries the
panels of the open tab.

![A dashboard with the tabs Hosts, Databases, Network and Storage. The tab Hosts has its own variable, and a row in it has the tabs CPU and Memory](images/dashboards/tabs.png)

### Links

The button _Links_ next to the variables opens the list of the links. With a large font or a
long name, it is below them. If the dashboard has only one link, the button has its name and
opens it directly.

![The list of the links of a dashboard. The last link is grey and says that its address is not a web page](images/dashboards/links-list.png)

The icon shows where a link goes:

- A link to another dashboard of the same Grafana server opens in the app.
- A link to the dashboards with certain tags opens a list of them. A dashboard is
  in the list if it has all of these tags.
- A link to any other page opens in the browser after a confirmation. The browser
  does not use the login of the app.

If the link is set up to include the time range or the values of the variables,
the other dashboard starts with them. An address that sets them itself has the
same effect, for example `?from=now-1h&to=now&var-job=node`. See
[Values from a link](variables.md#values-from-a-link).

Panels and values can have links too. The links of a panel have the same button, above the
chart when the panel is in full screen. A value with links has a mark. Tap it to see them.

In a chart, open the panel in full screen. The values below the chart have the mark. If they
are only a dash, tap a place in the chart first. This works for time series, state timelines, status histories,
trends, candlesticks, bar charts, XY charts, histograms, pie charts and heatmaps. A
heatmap only has links if its query [returns buckets](heatmap.md#options).

If an address is not a web page, for example one that starts with `javascript:` or
`intent:`, its link in the list is grey and says so.

![The value 50% of the host web-1 with the pages and dashboards that its links open](images/dashboards/links.png)

### Links from other apps

If somebody sends you a link to a dashboard in a chat or a mail, share it with DragonEye. Long
press the link or select the text, tap _Share_ and choose DragonEye. The text can have other words
around the link. If it has several links, the first one to a dashboard counts.

The dashboard opens with the time range, the time zone and the values of the variables from the
link. A link to one panel, which Grafana makes when you view a panel alone, opens this panel in
full screen. The back button then leads to its dashboard. For a copy of a repeated panel, the
dashboard opens instead.

DragonEye compares the address with the Grafana URL of your profiles and switches to the profile
that has this server. If several profiles have it, you can choose one. If the app lock is on, the
dashboard opens after you unlock the app.

![A sheet with the title Choose a profile and the profiles Office and Office as a guest](images/dashboards/shared-link.png)

If no profile has the server, DragonEye does not contact it. You can add a profile for this Grafana
and share the link again. The port has to be the same too, and a link with `http://` never matches,
because a profile always uses `https://`.

Short links, which contain `/goto/`, are not supported. Open such a link in the browser and share
the address that the browser then shows.

### Addresses from the server

Each user who can edit a dashboard, an alert rule or an annotation can write an address
into it. The app thus shows you the address before it opens. This applies to the links of a
dashboard, of a panel and of a value, to the text of a panel, to annotations and to
[alerts](alerts.md#open-alert). The name of the server is at the top, because it decides
where the address leads. The rest of it can contain values of the dashboard.

![The question before a page opens, with the name of its server, two warnings and the complete address](images/dashboards/address.png)

- _Not encrypted_ means that the address starts with `http://`.
- _Unusual characters_ means that the name of the server has characters outside of ASCII. Some
  of them look like other letters, for example the Cyrillic а. The warning has the name in the
  form that the browser uses, which starts with `xn--`.

_Copy address_ copies the address and opens nothing. An address that does not start with
`http://` or `https://` cannot open, because it could start another app. An address of a dashboard in the Grafana of the
profile opens in the app without a question.

### Errors

If a panel cannot be loaded, it shows the error, and the other panels are not
affected. _Query failed_ means that the data source or Grafana refused the query, and the
message below it says why. If a refresh fails, the panel keeps its last data and shows the error
with the time of the data above the chart. The low card of a single number only has a mark next to its
title. Open the panel in full screen to see the text.

![A dashboard in which the panel Uptime shows a server error above its last data, and the panel Data centers has a type that the app cannot show](images/dashboards/errors.png)

If the data of a panel stops a calculation of the app, the panel shows _This panel cannot be drawn_, and the
other panels are not affected. The app tries it again with the next data.

An error that concerns the whole server, for example an ended session, is shown
once at the top of the dashboard.

## Full-screen panel

Time series, state timeline, status history, candlestick, histogram and heatmap panels can be zoomed
in full screen:

- Zoom with two fingers and move the chart with one finger. The app then loads the
  data for the visible time, so a zoomed chart has more detail.
- Tap the chart to see the values at that time. To move the cursor, press and hold
  the chart and then move your finger. In a histogram, the cursor is on a bucket.
- To add an annotation, press and hold the chart without a movement. See
  [Add an annotation](#add-an-annotation).
- _Reset zoom_ goes back to the time range of the dashboard.
- _Use for dashboard_ sets the visible time as the time range of the dashboard and
  goes back to it. This is not available for a panel with a time shift, because
  its time is not the one of the dashboard.

While the chart is zoomed, it does not refresh by itself.

[Bar charts](bar-chart.md), [trend and XY charts](value-charts.md), [node graphs, canvases and
geomaps](diagrams.md) can also be zoomed, but their zoom only changes the view and loads no new
data. All other panel types are shown larger and cannot be zoomed. A single value does not fill the
whole screen.

In a state timeline, a state has a mark and a text next to its colour if it is wide
enough. If short states of the same kind are next to each other, they have one mark together. For a
short state, zoom in or tap it. The cursor shows the states of all rows at that time as text.

![A state timeline in full screen, with the time at the top and the states of each server as coloured bars](images/dashboards/full-screen-timeline.png)

With a mouse, the cursor follows the pointer without a click. If a keyboard is
connected, press the Tab key until the chart has a ring around it. Then these keys
work:

| Key                     | Action                                               |
| ----------------------- | ---------------------------------------------------- |
| Left arrow, right arrow | Move the cursor to the previous or next value        |
| Shift with an arrow     | Show an earlier or a later time                      |
| Plus, minus             | Zoom in or out                                       |
| E                       | Show the annotations and alerts of the visible time  |
| A                       | Add an annotation at the cursor, or in the middle    |
| Escape                  | Hide the cursor. Without a cursor, the app goes back |

The keyboard shortcuts screen of Android also lists them while the chart is open.

TalkBack reads the current state of each row, since when it has this state, and its
last changes. The keys above are available as actions of the chart.

When you move the cursor with a finger, the phone vibrates at each new value or
state. It also vibrates when you tap the round arrow, and when a single value or a
gauge on the screen crosses a threshold. If the touch feedback is off in the settings
of Android, there is no vibration.

If the panel has a description in Grafana, the button with the _i_ shows it.

![A CPU chart in full screen, with its period at the top and its legend at the bottom](images/dashboards/full-screen.png)

The button next to it, with the prompt of a terminal, opens the query of the panel in
the [query console](query-console.md). If the panel has several queries, choose one
from the menu. The query has the values of the variables that are set in the
dashboard, and the visible time. A Loki query opens there too if it gives
numbers. The button is not there if the panel has no such query and none for the
Prometheus of the profile.

If the profile has a Loki data source, the menu has _Show logs_. It opens the
[log screen](logs.md#from-an-alert-or-a-panel) with the labels of the first query and
the visible time.

### Share a panel

To send a chart to somebody, open it in full screen and tap _Share_ in the menu. The app makes an image and opens the
share sheet of Android, where you choose the app that gets it. For a table, the menu has _Share as image_ and
_Share as CSV_ instead. See [Export a table](table.md#export-a-table).

![The image of a chart, with its title, its period, the time of the data and all entries of the legend](images/dashboards/shared.png)

The image has the period that is visible, so zoom in first to share only a part. It is always complete, also if the
legend does not fit on the screen. A very large table is cut, and the last line of the image says so.

The image has the time at which the app read the data. This also applies to saved data, see
[Without a connection](offline.md).

The menu does not have _Share_ for texts, lists, log lines, traces and diagrams.

The other app can only read the file that you share. The app deletes the file after about one hour. If an upload is not
done by then, share the panel again.

If you leave the app before the share sheet opens, nothing is shared. The app would otherwise share while the app lock
is closed.

## Annotations and alerts

Time series panels and state timeline panels show the annotations of Grafana, and when
alerts were pending or firing. The marks are between the chart and its time labels:

| Mark                              | Meaning                                                                                          |
| --------------------------------- | ------------------------------------------------------------------------------------------------ |
| Triangle with a dashed line       | An annotation at one time                                                                        |
| Bar with two dashed lines         | An annotation with a start and an end. The time between them has a light colour in a time series |
| Filled bar with the severity mark | An alert was firing. The time also has a light colour in a time series                           |
| Bar that only has an outline      | An alert was pending, so its condition was true but not yet for the time that the rule waits     |

![A CPU chart with an annotation, an annotation with a start and an end, and an alert that is firing](images/dashboards/annotations.png)

The marks appear shortly after the chart. A chart that can have marks always keeps the space
for them, so it does not move.

If several alerts are active at the same time, they share one bar. A firing alert goes
before a pending one, and then the highest severity counts.

In full screen, tap a mark to see its details. If other marks are close to it, the
sheet has all of them. Tap a web address in the text of an annotation to
[open it](#addresses-from-the-server). Other formatting, such as HTML, is removed.
If more than 100 events are at this place, the sheet has the alerts that are still active and
then the newest events. Zoom in to see the others.

![The details of an annotation with its text, its time, its tags and its author](images/dashboards/annotation-details.png)

### Choose what is shown

Open the menu at the top of the dashboard and tap _Annotations_. The sheet has a
switch for each annotation query of the dashboard and the switch _Alert states_. A
change stays in the app until you leave the dashboard.

![The sheet with the switches of the annotation queries, and below them a notice for each query with a problem](images/dashboards/annotation-switches.png)

A chart has at most the newest 1,000 annotations of a query. For a query of Grafana, the
limit in the query applies, or 100 if it has none.

The app runs the queries of Grafana itself and of the Prometheus server in the
profile. A query of another data source has a switch without a function. If a query
fails, its answer is not complete or a filter is missing, the sheet says so and the menu entry has a mark.
The panels still show their data.

The app reads at most 500 alerts with one query. If there are more, it takes the ones that fire now first, and the sheet
says _Alert states not complete_.

A Prometheus query makes an annotation of each value above 0. An expression such as
`up == 0` returns the value 0 and thus shows nothing, also in Grafana. Use
`up == bool 0` instead, which returns 1 for a target that is down.

### Which alerts are on a chart

Grafana does not know which alert rules of Prometheus belong to a panel. The app
compares the expression of each alert rule with the queries of the panel. An alert is
on the chart if both use the same metric and if their labels do not exclude each
other. For example, an alert on `node_load1{job="node"}` is on a chart of `node_load1`,
but not on a chart of `node_load1{job="database"}`. If a query uses a recording rule, the app
also compares the metrics of that rule.

This can show an alert too many, for example if the rule and the panel use the
metric `up` for different purposes. The details of an alert have the expression of its
rule, so you can see why it is on the chart.

_Since before_ in the details means that the alert was already active at the start of
the chart and Prometheus does not have the time at which it began.

An alert is missing on a chart in these cases:

- The rule uses another metric, or no metric at all.
- The rule was renamed or deleted since then.
- The alert started and ended between two evaluations of the rule.
- The panel uses another data source than the Prometheus server in the profile.
- Grafana manages the alert. The app only reads the alerts of Prometheus.
- More than 500 alerts were active in the time range. The sheet of the menu entry
  _Annotations_ then has a notice.

An alert with _still active at_ in the details had not ended at this time. If the chart
ends after the current time, the bar of the alert ends at the current time.

The times are exact to the evaluation interval of the rule. For a long time range they are
less exact, because the app does not ask for more values than the chart can show. An alert
that was shorter than one of these steps still has a mark.

### Add an annotation

1. Open a time series or a state timeline in full screen.
2. Press and hold the chart at the desired time, and lift your finger without a
   movement.
3. Enter a text. Tags are optional. You can choose one that Grafana has or enter another
   one.
4. If the annotation has an end, turn on _Time range_ and set it.
5. Tap _Save_.

![The form for an annotation with its text, its tags, its start and the switch for the end](images/dashboards/annotation-form.png)

To mark a period, press and hold the chart, then move your finger to the other end and lift
it. The button _Add annotation_ below the chart opens the form with this
period.

All users of the dashboard can see the annotation. It is only on this panel. _Undo_ deletes
it again.

Grafana decides who can add an annotation. By default, this needs the
role Editor or Admin, or the permission to edit the dashboard. If you do not have it, a
hold only moves the cursor. The function is also not available if the switch _Annotations & Alerts_
of the dashboard is off, because the annotation would not appear, or if the app shows saved
data.

If Grafana refuses the annotation or is not reachable, the form stays open and shows the
reason. The app does not send it again by itself.

If you go back to the dashboard while the app saves, it continues, and the dashboard shows the
result.

_No answer_ means that the connection ended before Grafana answered, so the annotation may be
saved or not. The app loads the annotations of the chart again, and _Save_ has no function, because
it could add the annotation a second time. Close the form and look at the chart. If the
annotation is not there, add it again.

### Change or delete an annotation

The details of an annotation have the buttons _Edit_ and _Delete_ if you added
it to this dashboard. You cannot undo a deletion. To change the annotation of another person, use
Grafana.

If the profile uses the token of a service account, the annotations of this service account count as
yours. An annotation without an author is read-only.

## Without a connection

If the server is not reachable, a starred dashboard shows its last data and how old it is.
A dashboard without a star has no saved data. Some panels never have any:

- A panel with log lines or traces, or with a part of a log line in a label. See [Logs panel](#logs-panel).
- A panel with a data source other than Prometheus and Loki.
- An alert list and a news panel.

See [Without a connection](offline.md).

## Supported panels

The app applies the transformations of a panel. A panel can also use the data of
another panel, or a data source other than Prometheus. See
[Data of a panel](panel-data.md) for details.

The server-side expressions of Grafana are supported: math, reduce, resample,
threshold and classic conditions. Grafana calculates them, and a hidden query that
an expression uses does not appear in the panel. If an expression refers to a query
that does not exist, the panel shows the error of Grafana, for example _could not
find dependent node_.

Prometheus counts a sample in each bucket of a histogram that has a higher limit. If
the format of a query is _Heatmap_, the app subtracts these numbers, as Grafana does,
so each column, bar or line has only the samples of its own bucket.

The following options work in all panels: unit, decimals, minimum and maximum,
absolute and percentage thresholds, value mappings, display name, the text for no
value, and overrides.

All calculations of Grafana are supported, including the percentiles. If a stat, a gauge
or a bar gauge has several calculations, the app uses the first one. A legend and the
footer of a table show all of them.

The step of a query is never shorter than the scrape interval that is set in the
data source, unless the panel or the query has its own minimum. Without a scrape
interval in the data source, the app uses 15 seconds. If your account cannot list the
data sources, the app reads the scrape interval from the settings that the web
interface of Grafana uses.

| Panel       | Supported                                                                                                                                                                                                                                                                                                                                                                                                | Ignored or different                                                                                                                                                                                                                                                                                                      |
| ----------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| All         | The options above, and query errors as a notice                                                                                                                                                                                                                                                                                                                                                          | A fixed colour only keeps its hue. A continuous colour scheme uses [its own colours](panel-data.md#colours-of-a-value), and a line, a bar or a point of a time series uses the colour of its last value. A missing value has no threshold colour.                                                                         |
| Time series | Lines, bars and points, line interpolation, line width, fill, gaps, longest step before a gap, stacking (normal, percent, groups), constant and negative-Y transform, side and label of the axis, soft limits, centred zero, logarithmic and symmetric logarithmic scale (2 and 10), threshold lines and areas, legend with calculations, series that are hidden in the graph, the legend or the tooltip | At most two axes have labels. In the dashboard, the legend has at most 6 items or 3 table rows. Full screen shows all. A tap on the legend does not isolate a series. Grid lines, border, colour and width of the axis are ignored, and so are gradients, _Fill below to_, additional time zones and the time comparison. |
| Stat        | Calculation, orientation, text mode, colour mode, sparkline, alignment, wide layout, percent change and its colour                                                                                                                                                                                                                                                                                       | The text sizes are ignored, because the app chooses the largest text that fits.                                                                                                                                                                                                                                           |
| Gauge       | Calculation, orientation, text mode, threshold markers and labels, arc or circle, width of the bar, rounded ends, segments, end marker, gradient, sparkline, neutral value                                                                                                                                                                                                                               | The glow of the bar and of the centre, the minimum size and the text sizes are ignored.                                                                                                                                                                                                                                   |
| Bar gauge   | Basic, gradient and LCD mode, orientation, text mode, value mode, place of the name, unfilled area                                                                                                                                                                                                                                                                                                       | The size limits of the bars, the text sizes and the legend are ignored.                                                                                                                                                                                                                                                   |
| Table       | Header, sort order, choice of the result, cell height, column width and minimum width, alignment, wrapped text, hidden columns and headers, footer, lines in cells, tables in rows, data links. [All cell types](table.md#options-and-cell-types) are on their own page.                                                                                                                                 | No filter, no pages, and a tap on a column does not sort.                                                                                                                                                                                                                                                                 |
| Logs        | Time, level, wrapped lines, order of the lines, details of a line in full screen, several queries, variables in the query                                                                                                                                                                                                                                                                                | No deduplication. The time always has milliseconds. The size and the colours of the text, the displayed fields, the common labels, the download and the controls are ignored.                                                                                                                                             |
| Text        | Markdown, HTML, code                                                                                                                                                                                                                                                                                                                                                                                     | Markdown tables and images stay source text. Scripts, styles and iframes are removed. Only `http` and `https` links open.                                                                                                                                                                                                 |

These panel types have a page of their own: [alert list](alert-list.md),
[annotations list](annotations-list.md), [bar chart](bar-chart.md),
[candlestick](candlestick.md), [canvas, geomap and node graph](diagrams.md),
[dashboard list](dashboard-list.md), [flame graph and traces](flame-graphs-and-traces.md),
[heatmap](heatmap.md), [histogram](histogram.md), [logs table](logs-table.md), [news](news.md),
[pie chart](pie-chart.md),
[state timeline and status history](status-history.md), [table](table.md), and
[trend and XY chart](value-charts.md).

If a card has no space for all rows, categories or levels, its last line has the number of the ones that
are missing, for example _+6 more_. If one of these has a problem, the line has the mark of the worst
one. Open the panel in full screen to see them.

A panel of another type shows its type and [the reason](panel-data.md#panels-without-a-drawing).

### Logs panel

A logs panel shows the log lines of a Loki data source. The profile must have a Loki
data source, as described in [Profiles and login](profiles.md). Without one, the panel
shows _Choose a Loki data source in the profile to see these log lines_, and the app
does not query it. A panel with the lines of another data source, for example
Elasticsearch, is not supported.

![A dashboard with a logs panel above a chart. Each line has its time, its level and a bar in the colour of the level](images/dashboards/logs.png)

The lines scroll inside the panel. It starts at the newest line and stays there when
the dashboard refreshes, unless you scroll away. If the oldest line is first, the
newest line is at the bottom.

Tap the panel to open it in full screen. There, tap a line to see its full text, its
labels, the structured metadata and the fields of a line that is JSON or logfmt. A
button copies the line, and the menu of a label or a field copies its value.

_Show surrounding lines_ opens the lines before and after this line, from the data source
of the panel. See [Surrounding lines](logs.md#surrounding-lines).

![A logs panel in full screen, with one row for each line](images/dashboards/full-screen-logs.png)

![The details of a line, with its text, its labels in three groups and its fields](images/dashboards/log-line.png)

The panel shows as many lines as the query asks for, or as many as are set in the
data source. Without both, there are at most 1000 lines. The panel does not load older
lines at the end of the list.

_Show logs_ in the menu opens the query in the [log screen](logs.md), with the values
of the variables, the time of the panel and its data source. There, you can change the
query and load older lines. If the panel has several queries, the menu has an entry for
each of them.

![The menu of a logs panel with two queries](images/dashboards/logs-menu.png)

The saved data of a starred dashboard never has log lines. Without a connection, a logs
panel shows _Only metrics are saved_, and so does each other panel with log lines, for
example a table. This also applies to a graph if its query makes labels from the lines:

- `sum by (job) (rate({job="node"} |= "error" [5m]))` is kept, because `job` is a label
  of the stream.
- `sum by (msg) (rate({job="node"} | json [5m]))` is not kept, because `msg` is a part of
  the line. The stages `json`, `logfmt`, `pattern`, `regexp`, `unpack` and `label_format`
  have this effect, also if the labels do not show in the graph.

If the app cannot read the query, or does not know the type of its data source, the panel
is not kept either.
