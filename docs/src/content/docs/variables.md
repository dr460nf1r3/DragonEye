---
title: Dashboard variables
---

A variable is a value that the queries, the titles and the links of a dashboard use,
for example the name of a host. The app supports the variables of Grafana 13.

A button above the panels of the [dashboard](dashboards.md) shows the most important value
and the number of the other variables, for example _web-1:9100 + 4 more_. The most
important value is the one of the first variable that is a query, such as a host. If no
variable is a query, the app takes a value that the author of the dashboard entered, and a
data source or an interval only if there is nothing else.

Tap the button to open the list of all variables. A variable that Grafana has in the menu of
the dashboard is at the end.

![The list of all variables, with a warning at the variable Disk, a switch, two filters and the row to add a filter](images/variables/all.png)

If there is only one variable, the button shows its name and value, and opens its values
directly.

## Choose a value

Tap a variable in the list to choose a value. The list is then open again, so you can change
another one. A switch changes in the list itself. If the variable allows several values, select them
and tap _Apply_. _All_ is available if it is enabled for the variable in Grafana. From
9 values on, there is a search field.

![The variable Host with three of its values selected and the button Apply](images/variables/several.png)

If the variable permits it in Grafana, you can use a value that is not in the list.
Tap _Other value_, or enter the value in the search field.

A text box variable has a text field instead of a list. The value can be empty, and the
list then shows _None_. The _auto_ option of an interval variable depends on the time
range.

If another variable depends on the one that you change, its values are loaded again. A
value that does not exist any more is replaced, as in Grafana. Only the panels that use
a changed variable load again.

If _Refresh_ is set to _On time range change_ in Grafana, the values of the variable are
also loaded again at each refresh of the dashboard and when you change the time range.

## Filters

An ad hoc filter limits all queries of its data source to certain labels. Tap _Add
filter_ and choose the label, the operator and the value. To change a filter, tap it.
To remove it, tap the cross next to it.

![A filter for the label job, with the values node and mysql](images/variables/filter.png)

If the queries of a dashboard are very long, the app does not read all of them, and the
sheet shows _The list is not complete_. A label or a value that only some panels have can then
be missing in the list. In a filter you can still enter it: tap _Other value_, or type it into
the search field.

![The sheet of a filter with the notice that the list is not complete](images/variables/incomplete.png)

The operators depend on the data source. _is one of_ and _is none of_ are only available
for Prometheus. _is less than_, _is at most_, _is greater than_ and _is at least_ are only
available for Loki. They need a number, a duration or a size, and a query with a parser
such as `json` or `logfmt`.

If the app cannot put the filter into a query, the panel shows _A filter is missing_. It
then has more data than you chose. Open the panel in full screen to see which queries
this concerns. For an annotation query, the notice is in the sheet _Annotations_.

_Group by_ adds labels to the sums of the Prometheus queries. For example, `sum(up)` with
the label `job` gives one series for each job. It has no effect on Loki queries. The query
that you open in the [query console](query-console.md) does not have these labels.

## Repeated panels

If a panel, a row or a tab is repeated for a variable, the app shows one copy for each
selected value. The copies are next to each other or below each other, as set in
Grafana. The direction is only visible on a screen that shows the grid. If the variable
has no value, there is one copy with the value _None_.

The repeats of a dashboard can add at most 1000 panels and rows together, because the
phone would run out of memory otherwise. Each panel in the copy of a row counts, so a row
with nine panels has at most 101 copies. If there are more, a notice above the panels says
_Not all copies are shown_. Choose fewer values to see the others.

The app reads the first 2000 panels and rows of a dashboard itself. If it has more, the notice is
_Not all panels are shown_. Open the dashboard in Grafana to see the others.

## Kept values

The app keeps the values that you choose, for each profile and dashboard. They are
encrypted on the phone and not saved in Grafana. To go back to the values of the
dashboard, open the list of the variables and tap _Reset_. It is only there if a value is not
the one of the dashboard.

- A value that does not exist any more is replaced when you open the dashboard.
- If you sign out, delete the profile or change its Grafana URL, the values are deleted.
- The app keeps the values of the last 100 dashboards of a profile.
- The values of a dashboard are not kept if one of its variables has the values of a
  detected field of Loki, because these are parts of log lines.

Without a connection, a [saved dashboard](dashboards.md#without-a-connection) has the
values that it had when its data was saved. The list shows them, but you cannot change them.

A [widget](home-screen.md#widgets) has its own values, which are not encrypted.

## Values from a link

A link to a dashboard can set variables, for example `?var-job=node`. It is used even if
the variable does not offer the value, for example for a host that is down. It wins over
the value that the app keeps, and the kept value does not change until you change a
variable.

As in Grafana, `?var-job=All` selects _All_ if the variable has it, even if it also has an
option with the name `All`. Select such an option in the list of the variables instead.

Somebody else can write a link, so its values must not add a part to a query. The app
has these rules for each value that the variable does not offer, also if you typed it:

- Inside quotes, for example in `up{job="$job"}`, the value is only text. Quotation
  marks, backslashes and line ends in it do not end the text.
- Outside of quotes, for example in `rate($metric[5m])`, the value can only be a name, a
  number or a duration such as `5m`. If it is something else, the app does not send the
  query. The panel shows _Value not used_ with the name of the variable.
- A number outside of quotes starts with a digit and has no exponent. `5` and `0.5` are
  used, but `-5`, `.5` and `1e-5` are not.
- In a comment of an SQL expression, the rule for the text outside of quotes applies, and
  the app also refuses ad hoc filters and formats that add quotation marks. The same
  applies to a comment between `/*` and `*/` in a LogQL query.

A name can still change the result, because the app does not know which names have a
meaning at this place. For example, in `$a $x $b` the value `unless` for `x` makes another
operation than `and`, and `inf` as a limit removes the limit. If you open a link from
somebody else, look at the values in the list of the variables. A variable that is hidden in Grafana is
not there, but a link can set it too.

This is different from Grafana, which sends any text. If a text box of your dashboard
adds a part of a query, for example `| json`, the app refuses it. Change the variable in
Grafana to the type _Custom_ with the parts that you need as its values, and use it with
the format `raw`, e.g. `${filter:raw}`. The value that is saved in the dashboard also
works.

## If a variable fails

The button above the panels has a warning, and so has the variable in the list. Tap the
variable to see the reason. If a variable still loads, there is a loading sign at the same
places. The variable keeps its
last value, and you can enter another one if the variable permits it. _Try again_ loads the
values of all variables again.

![The variable Disk with the error Query failed, the message of the server and the button Try again](images/variables/failed.png)

The app stops a regular expression that takes too long. The message has the expression,
which must then be changed in Grafana.

If two variables use each other in their queries, neither can be loaded first. The
message _Variables use each other_ has their names. Remove one of the references in
Grafana.

If the notice _Shared variables are missing_ is above the panels, Grafana did not give the
variables of the folder or the organisation. Reload the dashboard. If the notice stays,
your account may not have the permission to read them.

## Not supported

- Variables that query a data source other than Prometheus and Loki. The variable keeps
  the value that is saved in the dashboard, and its page names the type of the data source.
- Scopes, which are experimental in Grafana.
- A variable of a type that the app does not know. It is in the list with its type, and the
  panels use the value that is saved in the dashboard.
- Conditions of a single query. The query always runs. Conditions of a row, a tab or a panel
  work.
- A custom variable in the JSON format whose whole JSON is the value of another variable.
- To add, change or delete a variable of the dashboard. Use Grafana for this.
