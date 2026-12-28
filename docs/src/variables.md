# Dashboard variables

A variable is a value that the queries, the titles and the links of a dashboard use,
for example the name of a host. The app supports the variables of Grafana 13.

Each variable has a button above the panels of the [dashboard](dashboards.md). If
there are more than four, the first button is _All variables_. It opens a list of all
of them, which is faster than to scroll through the buttons.

![The list of all variables, with a warning at the variable Disk, two filters and the button to add a filter](images/variables/all.png)

## Choose a value

Tap a variable to choose a value. If the variable allows several values, select them
and tap _Apply_. _All_ is available if it is enabled for the variable in Grafana. From
9 values on, there is a search field.

![The variable Host with three of its values selected and the button Apply](images/variables/several.png)

If the variable permits it in Grafana, you can use a value that is not in the list.
Tap _Other value_, or enter the value in the search field.

A text box variable has a text field instead of a list. The value can be empty, and the
button then shows _None_. The _auto_ option of an interval variable depends on the time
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

The operators depend on the data source. _is one of_ and _is none of_ are only available
for Prometheus. _is less than_, _is at most_, _is greater than_ and _is at least_ are only
available for Loki. They need a number, a duration or a size, and a query with a parser
such as `json` or `logfmt`.

If the app cannot put the filter into a query, the panel shows _A filter is missing_. It
then has more data than you chose. Open the panel in full screen to see which queries
this concerns.

_Group by_ adds labels to the sums of the Prometheus queries. For example, `sum(up)` with
the label `job` gives one series for each job. It has no effect on Loki queries. The query
that you open in the [query console](query-console.md) does not have these labels.

## Repeated panels

If a panel, a row or a tab is repeated for a variable, the app shows one copy for each
selected value. The copies are next to each other or below each other, as set in
Grafana. The direction is only visible on a screen that shows the grid. If the variable
has no value, there is one copy with the value _None_.

A panel or a row has at most 1000 copies, because the phone would run out of memory
otherwise. The copies of the rows around it count too. If there are more, a notice above
the panels says _Not all copies are shown_. Choose fewer values to see the others.

## Kept values

The app keeps the values that you choose, for each profile and dashboard. They are
encrypted on the phone and not saved in Grafana. To go back to the values of the
dashboard, tap _Reset_. It is behind the last variable, or in _All variables_ if there is
this button.

- A value that does not exist any more is replaced when you open the dashboard.
- If you sign out, delete the profile or change its Grafana URL, the values are deleted.
- The app keeps the values of the last 100 dashboards of a profile.
- The values of a dashboard are not kept if one of its variables has the values of a
  detected field of Loki, because these are parts of log lines.

Without a connection, a [saved dashboard](dashboards.md#without-a-connection) has the
values that it had when its data was saved. You cannot change them.

A [widget](home-screen.md#widgets) has its own values, which are not encrypted.

## Values from a link

A link to a dashboard can set variables, for example `?var-job=node`. It is used even if
the variable does not offer the value, for example for a host that is down. It wins over
the value that the app keeps, and the kept value does not change until you change a
variable.

Somebody else can write a link, so its values must not change what a query does:

- In a query, the app writes quotation marks, backslashes and line ends of a value in
  such a way that they are only text. This applies to all values, not only to the ones
  from a link.
- The formats `raw`, `regex` and others can switch this off in a dashboard. If a query
  uses the value of a link with `raw`, or with another format and one of these signs, the
  app does not send the query. The panel shows _Value of a link not used_ with the name
  of the variable. If you trust the value, choose it yourself in the variable. The query
  then runs.

This is different from Grafana. A text box variable that contains a part of a LogQL query
needs the format `raw` in the dashboard, e.g. `${filter:raw}`.

## If a variable fails

The button of the variable has a warning. Tap it to see the reason. The variable keeps its
last value, and you can enter another one if the variable permits it. _Try again_ loads the
values of all variables again.

![The variable Disk with the error Query failed, the message of the server and the button Try again](images/variables/failed.png)

The app stops a regular expression that takes too long. The message has the expression,
which must then be changed in Grafana.

If the notice _Shared variables are missing_ is above the panels, Grafana did not give the
variables of the folder or the organisation. Reload the dashboard. If the notice stays,
your account may not have the permission to read them.

## Not supported

- Variables that query a data source other than Prometheus and Loki. The variable keeps
  the value that is saved in the dashboard, and its page names the type of the data source.
- Scopes, which are experimental in Grafana.
- Conditions of a single query. The query always runs. Conditions of a row, a tab or a panel
  work.
- A custom variable in the JSON format whose whole JSON is the value of another variable.
- To add, change or delete a variable of the dashboard. Use Grafana for this.
