---
title: Logs
---

_Logs_ shows the lines of a Loki data source of Grafana. The app reads them with the
login of the profile, and Loki needs no address of its own. If the
profile has no Loki data source, the screen says so and _Open the profile_ leads to the
page where you can choose one. See also [Profiles and login](profiles.md).

![The log screen with two labels, two filters and lines of each level](images/logs/lines.png)
![The detail of a line with its time, its text and its labels](images/logs/line.png)

## Writing a query

In the mode _Builder_, tap _Add label_, choose a label and then its value. The list
has only the labels and values with a line in the chosen period. If yours is not in
the list, write it in the field. Tap a label again to change or remove it. With
_Matches_ and _Does not match_, the value is a regular expression, and each value
that you tap in the list is one more alternative.

_Line contains_ adds a text that each line must have. After the first character you
can change it to a regular expression. Tap a filter to remove it.

Loki needs at least one label with a value that is not empty. Until then, _Run_ is
off.

The mode _Code_ has the same query as LogQL text. You can write parsers and other
stages there, for example `{job="nginx"} | json | status >= 500`. The builder cannot
show such a query, so its button is off while the text has one. A query that gives
numbers, such as `count_over_time`, does not work in this screen.

If Loki refuses a query, its message is below the editor. The lines of the last query
stay, with a note that names this query.

## From an alert or a panel

_Show logs_ is a button of an [open alert](alerts.md#open-alert) and an entry in the
menu of a [panel in full screen](dashboards.md#full-screen-panel). The back gesture leads
back to the alert or the panel.

A logs panel opens its own query. An alert and a panel with a Prometheus query have
only labels, so the app asks Loki which of these labels it has, and searches with them.
For an alert, it leaves out `alertname` and `severity`, because they describe the alert
and not the program that writes the lines.

This works if Loki and Prometheus use the same names and values for a label, for
example `job` or `instance`. If Loki has the label with another value, the screen says
_No lines_, and you can tap the label to change it. If Loki has none of the labels in
the period, the screen names them, and _Build a query_ opens the builder.

![The log screen after a link whose labels are not in Loki](images/logs/no-labels.png)

## Reading the lines

The newest line is at the top. The colour bar and the word next to the time are the
level, which comes from the label `detected_level` or `level`. The app does not guess
a level from the text.

At the end of the list, the app loads older lines until the start of the period. It
keeps at most 10,000 lines, or fewer if the lines are very long. To see older ones, choose a shorter period or add a
filter. If more lines have exactly the same time than Loki gives in one answer, a
notice in the list says that lines can be missing at this place.

Pull the list down to load the newest lines. The list does not follow new lines alone.

_Display and limit_ in the menu has two settings for all profiles. If _Wrap long
lines_ is off, each line has one row that scrolls to the side. The other setting is
the number of lines in one request, from 100 to 2000.

## Details of a line

Tap a line to see all of its text, the time with nanoseconds, its labels and its
structured metadata. If the text is JSON or logfmt, its fields are in a list. In a
wide window, the details are next to the list.

The menu of a label has _Filter for this value_ and _Filter out this value_, which
change the query and run it. If the query already has the filter, _Filter for this
value_ removes it. A field of the text has no filter, because Loki first needs a
parser for it.

You can copy the line and each value. A line with more than about 260,000 characters
is too long for the clipboard of Android.

A program can write characters that nobody sees, or that turn the text around them. The app
shows them as their number, for example `\u202E`. The colour codes for a terminal are left
out of a line, but a label or a value shows them too, and an empty value is `""`.
A label or a value has two backslashes for each one in its text. A copy
and a filter have the exact text.

## Saved queries

The bookmark in the top bar saves the query with a name, and the clock next to it
opens the [history and the saved queries](query-history.md). They share their list
with the query console, so a name can only be there one time.

## What the app stores

The app stores the text of a query until
[the session ends](query-history.md#without-a-session), and a saved query longer than
that. It never stores a log line on the phone.

For this reason, the [saved data](dashboards.md#without-a-connection) of a starred
dashboard leaves out each logs panel. It also leaves out each other panel that has a
query for Loki and text in its answer, for example a table or a stat. Without a
connection, these panels show _Not in the saved data_. A panel with only numbers from
Loki is saved with its labels.
