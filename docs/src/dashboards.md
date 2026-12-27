# Dashboards

The app shows the dashboards of the Grafana server in the active profile. If
there is no profile, add one first, as described in
[Profiles and login](profiles.md).

The app only reads dashboards. To add or change a dashboard, use Grafana. The
only thing that the app changes in Grafana is the star of a dashboard.

## Dashboard list

The list contains every dashboard that your Grafana account can see. The starred
dashboards are at the top. Below them are the dashboards without a folder, and
then all folders by name. A starred dashboard is also in its folder.

- To find a dashboard, enter one or more words in the search field. A dashboard
  matches if each word is in its title, its folder or one of its tags.
- To star a dashboard or to remove the star, tap the star. If Grafana refuses the
  change, the star goes back and the app shows the error.
- To load the list again, pull it down.

On a wide screen, the dashboard opens next to the list.

If the session has ended, the app shows _Sign in_ instead of the list.

## Dashboard

On a phone, the panels are in one column, in the order in which Grafana has them
from left to right and from top to bottom. A wider screen shows two columns, or
the grid of Grafana. The app makes low charts higher and limits the height of
tables on a phone, so the heights are not the same as in Grafana.

Tap the title of a row to show or hide its panels. Tap a panel to open it in full
screen.

The app only queries the panels that are on the screen, so a panel starts to load
when you scroll to it.

### Time range and refresh

The toolbar at the bottom shows the time range. Tap it to choose another one.
_Quick_ has the ranges of the time picker in Grafana, except the ones of the
fiscal year. _Absolute_ takes a start and an end, in the time zone that is shown
below them.

The round arrow loads all visible panels again. The button next to it sets the
refresh interval, from 5 seconds to 1 day, or _Off_. The app only refreshes while
the dashboard is on the screen.

The time range, the refresh interval and the values of the variables start with
what is saved in the dashboard. Your changes stay in the app and are not saved in
Grafana. They are gone after you leave the dashboard.

### Variables

Each variable has a button above the panels. Tap it to choose a value. If the
variable allows several values, select them and tap _Apply_. _All_ is available if
it is enabled for the variable in Grafana. A search field appears if there are
many values.

If another variable depends on the one that you change, its values are loaded
again. Variables of a type that the app does not support have a button without a
function.

### Links

The links of a dashboard are below the variables. The icon shows where a link
goes:

- A link to another dashboard of the same Grafana server opens in the app.
- A link to the dashboards with certain tags opens a list of them. A dashboard is
  in the list if it has all of these tags.
- A link to any other page opens in the browser, which does not use the login of
  the app.

If the link is set up to include the time range or the values of the variables,
the other dashboard starts with them. An address that sets them itself has the
same effect, for example `?from=now-1h&to=now&var-job=node`.

A link is not shown if its address is not a web page, for example one that starts
with `javascript:` or `intent:`.

### Errors

If a panel cannot be loaded, it shows the error, and the other panels are not
affected. _Query failed_ means that Prometheus or Grafana refused the query, and the
message below it says why. If a refresh fails, the panel keeps its last data and shows the error
with the time of the data above the chart.

An error that concerns the whole server, for example an ended session, is shown
once at the top of the dashboard.

## Full-screen panel

A time series panel can be zoomed in full screen:

- Zoom with two fingers and move the chart with one finger. The app then loads the
  data for the visible time, so a zoomed chart has more detail.
- Tap the chart to see the values at that time. To move the cursor, press and hold
  the chart and then move your finger.
- _Reset zoom_ goes back to the time range of the dashboard.
- _Use for dashboard_ sets the visible time as the time range of the dashboard and
  goes back to it. This is not available for a panel with a time shift, because
  its time is not the one of the dashboard.

While the chart is zoomed, it does not refresh by itself. The other panel types
are shown larger, but cannot be zoomed. A single value does not fill the whole
screen.

If the panel has a description in Grafana, the button with the _i_ shows it.

## Without a connection

The app keeps the last data of a starred dashboard on the phone, encrypted. If the
server is not reachable, or if the reverse proxy answers with status 502, 503 or
504, the app shows this data and how old it is.

- Only starred dashboards that you opened in the app are kept.
- Only panels that were loaded have data. The others show _Not in the saved data_.
- The time range and the variables stay as they were when the data was saved.
- The list only shows the saved dashboards and the age of their data. This also
  works if you start the app without a connection.
- If you remove the star, the saved data of this dashboard is deleted. If you
  remove it in Grafana, this happens the next time the app loads the list.

## Supported panels

The app queries Prometheus only. It does not apply transformations. A panel that
has transformations shows the data without them, with a notice above the chart.

The following options work in all panels: unit, decimals, minimum and maximum,
absolute and percentage thresholds, value mappings, display name, the text for no
value, and overrides.

| Panel          | Supported                                                                                                                                                                                                                          | Ignored or different                                                                                                                                                  |
| -------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| All            | The options above, and query errors as a notice                                                                                                                                                                                    | A fixed colour only keeps its hue. The continuous colour modes use the colours of the series. A missing value has no threshold colour.                                |
| Time series    | Lines, bars and points, line interpolation, line width, fill, gaps, stacking (normal, percent, groups), side and label of the axis, soft limits, logarithmic scale (2 and 10), threshold lines and areas, legend with calculations | At most two axes have labels. In the dashboard, the legend has at most 6 items or 3 table rows. Full screen shows all. A tap on the legend does not isolate a series. |
| Stat           | Calculation, orientation, text mode, colour mode, sparkline                                                                                                                                                                        | The wide layout and the percent change are ignored.                                                                                                                   |
| Gauge          | Calculation, orientation, threshold markers and labels                                                                                                                                                                             | The gauge is always an arc. The sparkline is ignored.                                                                                                                 |
| Bar gauge      | Basic, gradient and LCD mode, orientation                                                                                                                                                                                          | Name and value are always visible.                                                                                                                                    |
| Table          | Header, sort order, coloured cells, choice of the result                                                                                                                                                                           | No filter, no pages, and a tap on a column does not sort. The cell height is ignored.                                                                                 |
| State timeline | Merging of equal values, visibility of values, thresholds, value mappings, legend                                                                                                                                                  | The legend has at most 8 items. Pages, row height, alignment of values and fill opacity are ignored.                                                                  |
| Text           | Markdown, HTML, code                                                                                                                                                                                                               | Markdown tables and images stay source text. Scripts, styles and iframes are removed. Only `http` and `https` links open.                                             |

A panel of another type shows _The app cannot show panels of the type_ and the
name of the type.
