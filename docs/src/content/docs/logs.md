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
show such a query, so its button is off while the text has one.

A query that gives numbers, for example with `count_over_time`, does not run in this
screen. Tap _Open in the query console_ to see it as a graph in the
[query console](query-console.md#logql), with the same period.

![The log screen with a query that gives numbers and the button for the query console](images/logs/numbers.png)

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

Pull the list down to load the newest lines. To see new lines without this, use
[_Live_](#new-lines-live).

_Display and limit_ in the menu has two settings for all profiles. If _Wrap long
lines_ is off, each line has one row that scrolls to the side. The other setting is
the number of lines in one request, from 100 to 2000.

## New lines live

Tap _Live_ next to the period to run the query and then see each new line as soon as Loki
has it. _Live_ is off while the query is not complete, and also for a query that gives
numbers. If the period has a fixed end, _Live_ changes it to the last hour.

![The log screen during a live tail with the number of lines per second](images/logs/live.png)

The newest line is at the top. If you scroll down or open a line, the list does not move, and a
button shows how many new lines are waiting. Tap it to go to the newest one. A new query or
period continues live. _Stop_ ends the live tail and keeps the lines.

The list keeps the same number of lines as after a normal query, so a new line can remove the
oldest one. Loki leaves out lines if the log is too fast for the connection. In this case, a
notice in the list has the number that Loki reports, and more lines can be missing. A filter
helps, because Loki then sends fewer lines.

The screen of the phone stays on during the live tail. If you leave the app for more than 5
seconds, the live tail pauses, and it loads the lines that you missed when you come back.
After a lost connection, the app tries again for 10 minutes.

By default, Loki permits 10 live tails at the same time and closes each one after an hour. The
app then opens a new one. If too many are open, for example in Grafana, the screen says
_Too many live tails_. The limits are `max_concurrent_tail_requests` in the
section `limits_config` of Loki and `tail_max_duration` in the section `querier`.

### Reverse proxy

The live tail is a WebSocket through Grafana. If the query works but the screen says _No
WebSocket to Loki_, a reverse proxy before Grafana does not forward WebSockets. Caddy
forwards them without a setting. nginx needs the two headers `Upgrade` and `Connection`:

```nginx
map $http_upgrade $connection_upgrade {
    default upgrade;
    ''      close;
}

server {
    location / {
        proxy_pass http://127.0.0.1:3000;
        proxy_http_version 1.1;
        proxy_set_header Host $http_host;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection $connection_upgrade;
    }
}
```

`map` is in the `http` block of nginx and not in `server`. Replace `http://127.0.0.1:3000`
with the address of your Grafana.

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

## Surrounding lines

A filter hides the lines that explain an error. Open the details of a line and tap _Show
surrounding lines_ to see what the same program wrote before and after it. This also
works for a line of a [logs panel](dashboards.md#logs-panel) in full screen.

![The surrounding lines with the open line in the middle](images/logs/surrounding.png)

The screen shows all lines of the stream, which is the set of lines with the same labels. The
filters and the parsers of your query do not count here. The line that you opened is
marked, the newer lines are above it, and the older ones are below.

_Load newer lines_ and _Load older lines_ add more lines at each end. The list goes at
most 7 days back and 7 days forward. When an end has no more lines, a text there says so. The screen does
not wait for new lines. Use [_Live_](#new-lines-live) for them.

The button in the top bar opens the same lines in the log screen, where you can change the
query. The back gesture leads back to your place in the list.

If a Loki before version 3 has a query with a parser, a label of the parser can replace the
value of a label of the stream. The surrounding lines are then empty.

## Saved queries

The bookmark in the top bar saves the query with a name, and the clock next to it
opens the [history and the saved queries](query-history.md). They share their list
with the query console, so a name can only be there one time.

## What the app stores

The app stores the text of a query until
[the session ends](query-history.md#without-a-session), and a saved query longer than
that. It never stores a log line on the phone. This is also true for the surrounding lines.

For this reason, the [saved data](dashboards.md#without-a-connection) of a starred
dashboard leaves out each logs panel. It also leaves out each other panel that has a
query for Loki and text in its answer, for example a table or a stat. Without a
connection, these panels show _Not in the saved data_. A panel with only numbers from
Loki is saved with its labels.
