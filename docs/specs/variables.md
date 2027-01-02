# Dashboard variables

The variables of a dashboard work in the app as they do in Grafana 13.4.

## 1. Decisions

- For the viewer of a dashboard, the variables have the functions of Grafana 13.4 except the ones of section 14. The app
  does not edit a variable.
- The reference is `@grafana/scenes` 9.3.0, because the web interface of Grafana 13.4 runs its dashboards with it.
  Ported code from the older engine of Grafana stays where both have the same result.
- The types are query, custom, constant, interval, text box, data source, switch, ad hoc filters and group-by.
- The app reads both forms of the schema. It reads the v2 form only for a dashboard that was saved in it (section 3).
- A variable can use Prometheus and Loki. A variable of another data source keeps its saved value and says so.
- The app puts ad hoc filters into the query itself, as the web interface does.
- For group-by, the Prometheus plugin on the server puts the labels into the query.
- The app keeps the last values for each profile and dashboard on the device.
- A stat widget has its own values, which the user selects when the widget is set up.

## 2. Reference sources

| Repository                    | Version | Licence    | What the app takes from it                                 |
| ----------------------------- | ------- | ---------- | ---------------------------------------------------------- |
| `grafana/scenes`              | 9.3.0   | Apache-2.0 | Formats, field paths, options, URL form, filters, tests.   |
| `grafana/grafana`             | 13.4.0  | AGPL-3.0   | Repeats, group-by migration, conditions, global variables. |
| `grafana-prometheus` (plugin) | 13.2.5  | AGPL-3.0   | Variable functions, filters in PromQL, tests.              |
| `grafana-loki-datasource`     | 13.2.5  | AGPL-3.0   | Variable functions, filters in LogQL, tests.               |

- Section 9.5 of the base specification applies to each ported file. `NOTICE.md` has a table for `grafana/scenes`.
- A file has code of one origin only, because the two licences are different.

## 3. Dashboard schema

- `/api/dashboards/uid/<uid>` always returns the classic form. Grafana converts a v2 dashboard for it.
- The conversion loses the variables of a row and of a tab. It changes tabs into rows, and it drops the conditions
  that show or hide a panel.
- The app thus reads `/apis/dashboard.grafana.app/v1/namespaces/<ns>/dashboards/<uid>` first. The field
  `status.conversion.storedVersion` names the form in which the dashboard was saved. It is `v2` for a dashboard in the
  v2 form and `v0alpha1` for a classic one, also in the answer of the other version.
- If the saved form starts with `v2`, the app reads the same dashboard again with `v2` in the path. It does not read
  each dashboard as `v2`, because a classic dashboard would then depend on a conversion that it does not need.
- If the newer API does not exist or refuses the request, the app uses the classic API. The same applies if
  `status.conversion.failed` is true. An error of the connection or of the login does not start a second request.
- The notice that the sections are simplified appears only when the answer of `v1` names the v2 form and the server then
  refuses `v2`. The classic API calls each dashboard `v0alpha1`, so the app cannot give the notice there.
- The namespace in the path is the field `namespace` of `/api/frontend/settings`.
- Only the newer API has the annotations of the dashboard, for example its folder and its shared variables. The classic
  API does not have them.
- A conversion drops a variable of an unknown type. The app thus reads a classic dashboard only as `v1`.
- `data:grafana` writes the variables, the settings, the panels and the annotation queries of the v2 form with the names of
  the classic form.
  One parser thus reads the options of both, and only `data:grafana` knows that two forms exist.
- The v2 parser reads the grid, the automatic grid, rows, tabs and rows in rows.
- The automatic grid becomes a grid with 24 columns. The height of its rows is rounded up to whole rows of the grid. A
  repeated panel in it starts on its own line.
- The key of a section comes from the titles of the section and of the ones around it. It stays the same when another
  section is added before it.
- A tab has its own state in the dashboard screen. A dashboard with tabs shows a `PrimaryScrollableTabRow` below the
  variables. A panel in a closed tab does not load.

### Section variables

- A row or a tab can have own variables. They count only for the panels of this section.
- A name is searched from the panel outwards: the value of a repeat, the section, the outer section, the dashboard.
- The variables of a section have a button of their own at the top of the section (section 11).

### Conditions

- A row, a tab or a panel of an automatic grid can have conditions on a variable, on the time range and on its data.
- The conditions of a group are joined with "and" or "or". The group then shows or hides the element.
- A condition on the time range is met when the range is at most as long as its value.
- A condition that the app cannot evaluate does not hide the element. This includes a condition on the data of a row or
  a tab, which Grafana also ignores.
- The variables and the time range are evaluated while the dashboard is resolved. A condition on the data needs the
  answer of the query, so the panel is visible until its first answer.
- A panel that is hidden by a variable or by the time range runs no query.

## 4. Types and options

- Each type of the classic form with a `type` that the app does not know keeps its saved value. Its row in
  the sheet is disabled and names the type.
- Switch: Two values, "enabled" and "disabled". A value from a link that is neither of them is ignored. Its row in the
  sheet is a `SwitchRow` that changes the value with one tap.
- Constant: Hidden. Its value can use other variables.
- Custom: As text or as JSON. The text and the JSON can use other variables, which gives a chain.
- Interval: A value from a link that is not in the list is added to the list.
- Data source: The entry "default" exists only if the saved value is `default`.

A query variable also has these fields:

- `regexApplyTo` applies the regular expression to the value or to the text.
- `staticOptions` adds fixed options before, after or in the order of the found ones.
- `allowCustomValue` permits a value that is not in the list. The default is true.
- The answer of a query can have more fields for an option. `${var.field}` reads them.
- If the data source is itself a variable with several values, the app asks each one and joins the options.
- If the query contains `$__searchFilter`, the search field of the sheet runs the query again. It waits 300 milliseconds
  after the last key.

### Value after the options are loaded

- One value is searched by value and then by text. A list keeps only the values that exist.
- A value from a link stays at the first load, also when it is not in the list.
- If the value does not exist, the new value is "All" if the variable has "All", otherwise the first option.
- Without options, the value is "All", an empty list or an empty text, in this order of preference.
- The value `$__all`, the text `All` and the custom value of "All" in a link all mean "All" for a variable that has it.
  The variable decides this and not the link, because only the variable has a type. A text box keeps each text, and a
  variable without "All" keeps an option with the name `All`.
- As in Grafana, `All` as the first value of a link means "All" also if the variable has an option with that name. At
  another place it is the option. `$__all` counts as the last or the only value, and in front of other values it is
  ignored. So a link that Grafana or the app writes for the option `All` alone opens with "All".
- Only the text of a link has this meaning. The app reads it one time, when the dashboard opens
  (`Dashboard.startSelection`). An option `All` that the user selects stays this option, also after a refresh that
  fails.

### Functions of the data sources

- Prometheus: `label_names()`, `label_names(metric)`, `label_values(label)`, `label_values(selector, label)`,
  `metrics(pattern)` and `query_result(query)`.
- A Prometheus query without a function reads `/api/v1/series` for the time range and gives one option for each series.
- `label_names(metric)` searches the text in the metric name and never returns `__name__`.
- Loki: `label_names()`, `label_values(label)` and `label_values(selector, label)`, as text and as the JSON of the
  plugin. The JSON form also has the values of a detected field, for which Loki reads up to 1000 lines. A selector `{}`
  counts as no selector, and an unknown function has no options and sends no request.
- The text and the fields of a Loki query have the format of a LogQL expression, and not the one of PromQL.

## 5. Order and refresh

- The variables load in groups. A group has all variables whose dependencies have a value.
- Variables that use each other do not block the dashboard. The first one of the cycle gets the open reference as text.
  It keeps the options that it finds and has a notice with the names of all variables of the cycle. A variable that only
  uses one of them waits for its value.
- A change of a value loads only the variables that depend on it, directly or through another one.
- A change of the time range loads only the variables with `refresh` "On time range change", and then the ones that
  depend on a changed value. Each refresh of the dashboard loads them too, because a time such as `now-1h` then has
  another meaning. A value that does not exist any more follows section 4, and the panels only start again if a
  variable has something new.
- `refresh` "Never" loads at the start of the dashboard, as in Grafana 13.4.
- A panel waits only for the variables that it uses. The other panels start at once.
- A variable that fails keeps its value. The button and its row in the sheet have a warning, and its page shows the message with "Try again",
  which resolves the dashboard again.
- The variables of a section load with the dashboard, also when its tab is closed. The titles and the conditions of the
  tabs need them.
- An error of the whole server, for example an ended session, is shown for the whole dashboard.

## 6. Interpolation

- `$name`, `${name}`, `${name:format}`, `[[name]]` and `[[name:format]]` are read, and also `${name.field}`,
  `${name["field"]}` and `${name.0}`.
- The formats are `csv`, `regex`, `pipe`, `glob`, `json`, `queryparam`, `customqueryparam`, `percentencode`,
  `uriencode`, `sqlstring`, `singlequote`, `doublequote`, `text`, `raw`, `lucene`, `html`, `distributed`, `join` and
  `date`. An unknown format is `glob`.
- `date` works for each variable with a number and has the arguments `iso`, `seconds`, `ms` and a pattern.
- `html` escapes `&`, `<`, `>`, `'` and `"`. `lucene` gives `__empty__` for an empty list.
- The custom value of "All" is used without a format, except for `text`, `percentencode` and `queryparam`. It can use
  other variables.
- The text of a text panel gets the values with `html`, and as code with `raw`. In Markdown, the signs of Markdown get
  the codes of HTML too. If the dashboard does not offer the value, this also applies to a reference with a format, so
  `${name:raw}` cannot add a link to the text.
- `singlequote` and `doublequote` also escape `\` and a line end, which Grafana does not do.
- The text of a query, of the options of all variables, or of all copies together has at most 1,000,000 signs from
  values (`MOST_SIGNS`). A variable in a variable can double the length at each step, so 30 constants would need more
  memory than a server has. The variable or the panel then says that the text is too long.
- A format stops while it joins the values as soon as the text is too long. A long name or argument, as in
  `${job:join:<text>}`, is in the text one time for each value, so a check of the complete text would be too late.
- The queries of all panels in the sheet of a filter share one limit, because the sheet has them in the memory together.
  Equal queries, for example of copies, count one time, and writing all of them has a limit of 20,000,000 signs. The
  sheet leaves out the queries after the limit. It then does not offer a label or a value that only the other panels
  have, and a notice above the list says so.
- The references of a text are read from its start to its end, sign by sign, so the time only grows with the length.
- A label value in PromQL is always escaped, also its quotation marks. Grafana does this only with an
  experimental switch. Without it, a value with `"` breaks the query.

The built-in variables are:

- Time: `__from`, `__to`, `__range`, `__range_s`, `__range_ms`, `__interval`, `__interval_ms`, `__rate_interval`,
  `__rate_interval_ms`, `__timezone`, `__url_time_range`.
- Place: `__dashboard` with `uid` and `title`, `__user` with `id`, `login` and `email`, `__org` with `id` and
  `name`, `__namespace`, `__url` with `path` and `params`, `__all_variables`, `__theme` with the colour paths that
  the app theme has.
- Data, in a link of a panel or a field: `__value`, `__data`, `__series`, `__field`.

- The interval variables of a panel query stay in the query, because the plugin on the server knows the scrape interval.
- The login, the e-mail address and the organisation come from `/api/user` and `/api/org`. The session has the login
  only after a login with OIDC, and a service account has no user there. The app makes these requests only when a text
  of the dashboard or a shared variable names `__user`, `__org` or `__namespace`. If they fail, the references stay
  open.
- `__theme` stays in the resolved text. The screen replaces it with `withThemeColors` when it draws, because only the
  screen knows the theme.
- `${__url}` is the address of the same dashboard in Grafana, because the app has no address of its own. It has no slug.

### Annotations

- The queries for annotations get the values and the ad hoc filters from the same code as the queries of a panel, so the
  escape rules are the same. `EventQueries` does this.
- Each value of a variable in a tag is an own tag. The app does not run a query for tags that has no tag.
- The name of a query and the formats of its title and its text have the values too. Grafana leaves a variable in a
  format as it is.
- If a query cannot have a value, it is not sent, and the menu of the annotations names it. If it cannot have a filter,
  it runs without the filter, and a notice in the sheet of the annotations says so.
- The rights for annotations are only in the answer of the classic API. The app thus asks this API at the same time as
  the v1 API. If it does not answer, the dashboard opens without the rights, and the user cannot add an annotation.

## 7. Ad hoc filters and group-by

- A filter has a label, an operator and one or more values. The operators are `=`, `!=`, `=~`, `!~`, `<`, `<=`, `>`,
  `>=`, "one of" and "not one of".
- PromQL has no `<`, `<=`, `>` and `>=` for a label. The app does not offer them for Prometheus, and a query stays
  without a filter that a link sets with one of them.
- The filters apply to each query whose data source is the data source of the variable, after its own variables
  are resolved. A filter without a label or a value does not count.
- "One of" with the value `$__all` and `=~` with `.*` mean "All". Such a filter stays in the variable and in a link, but
  no query has it, and `${filters["env"]}` gives an empty text for it.
- The app parses the query and adds each filter to each selector as a matcher. "One of" becomes `=~` with the values
  joined by `|`.
- If the query itself has a matcher with the same label and the same value, it gets the operator of the filter, as in
  Grafana. A matcher that another filter added stays, so `env="a"` and `env!="a"` are both in the query and find
  nothing.
- The names of metrics with special characters, for example `{"metric.name"}`, keep their form.
- A query that cannot be parsed runs without a change, and the panel shows a notice that the filter is missing in it.
  Grafana adds the filter to the part that it can read. The app does not, because the user cannot see which part of the
  query has no filter then. A selector with `or` in its braces also counts as not readable.
- `$filters` in a query gives the filters as text, and the app then does not add them again. The text leaves out a
  filter that the data source cannot have, and the panel shows the same notice.
- The labels in the editor come from the queries of the dashboard, so the list has only labels that exist there. If the
  dashboard has `defaultKeys`, these are the list. A dashboard with many metrics needs one request for each 20 of them.
- Grafana 13.4 has no own type for group-by. It moves the variable into the ad hoc variable with the same data source.
  The app does the same, and a group-by variable without such an ad hoc variable is dropped.
- An old link can have the name of the group-by variable. Its labels replace the groups, as in Grafana.
- The app sends the labels as `groupByKeys` in `/api/ds/query`. The Prometheus plugin adds them to each aggregation, so
  `sum(up)` with the key `job` gives one series for each job. The query that the panel shows and opens in the console
  does not have the labels, and the app says so.
- The web interface with the plugin 13.2.5 ignores group-by, because the plugin reads two switches that Grafana 13.4
  does not have any more. The app thus shows a group that the web interface of the same server does not show.
- Loki has no group-by. The variable then has no function in the queries of Loki.
- The Loki plugin does not have "one of" and "not one of", so the app does not offer them for Loki. A link can still set
  them.
- In LogQL, a filter goes into the stream selector if one selector of the query already has its label, or if the query
  has no parser. With a parser, it goes behind the last stage that gives or reads labels, because the label can come
  from the lines. A selector without a matcher always gets the filter, because Loki refuses it otherwise.
- `<`, `<=`, `>` and `>=` compare a number, a duration or a size, and LogQL has no quotes for them. The app accepts only
  digits, letters and points after a first digit there. Any other value, or a query without a parser, gives the notice
  that the filter is missing.
- LogQL has no quotes for a label. A filter whose label is not a name, which only a link can set, gives the same notice.
- Grafana writes the filters of LogQL between backticks. The app writes them between double quotes with escapes, because
  a backtick in a value would end the text.
- If one part of a query has a parser and another one has none, Grafana writes the filter in front of the query. The app
  puts it into the selector of the part without a parser.
- The labels in the editor of a Loki filter come from all streams that the other filters leave, because Loki accepts
  only one selector for them. The queries of the dashboard do not limit them.
- The query console and "Show logs" get the query with the filters, so they show the data of the panel.

## 8. Repeats

- A panel or a row repeats for each value of a variable with several values. Another type gives no copy.
- Without a value there is one copy with the text "All" or "None".
- Copies in the horizontal direction use the full width. A panel that was next to them moves down, as in the grid of
  Grafana.
- A panel can repeat in the horizontal direction with `maxPerRow` or in the vertical direction. A row and a tab
  repeat in their own order.
- A panel in a repeated row uses the value of the row. A panel that also repeats does so inside each row.
- Two options with the same value are one option, also in the list of the author and in a link. Each copy thus has its
  own key.
- A copy has a stable key from the value, not from the position. A change of the values keeps the scroll position, the
  loaded data and the opened rows of the copies that remain.
- Difference from Grafana: All repeats of a dashboard add at most 1000 panels and rows together (`MOST_COPIES`). A copy
  of a row or a tab counts with each panel and row in it, also with the ones that have no repeat of their own. The first
  copy is in the place of the original and counts nothing, so each panel that the app reads is there. The first copies
  stay, in the order of the dashboard, and a notice above the panels says that some are missing. Rows in rows count
  level by level. Grafana has no limit, but a phone would run out of memory.
- Difference from Grafana: The app reads the first 2000 panels and rows of a dashboard (`MOST_PANELS`), in the order of
  the screen, and a notice above the panels says that some are missing. The number is far above what a person can read
  on a phone, and a phone still has the memory for them with the copies of the repeats. The time and the memory to read
  a dashboard grow linearly with its size.
- The cost: 100 copies of a row fit with nine panels, and with ten panels only 91 copies are there.

## 9. Variables that Grafana adds

- A folder or an organisation can have shared variables. A dashboard names the ones that it uses in the annotation
  `grafana.app/useCrossDashboardVariables`. Without the annotation, the app makes no request for them.
- The app reads them from `/apis/dashboard.grafana.app/v2beta1/namespaces/<ns>/variables`, one request for the
  global ones and one for the folder of the dashboard. The label selectors are `!grafana.app/folder` and
  `grafana.app/folder=<uid>`. A Viewer can read the variables and cannot create one.
- A variable of the dashboard wins over one of the folder, and the folder wins over the global one. The sheet shows the
  global ones first, then the ones of the folder, then the ones of the dashboard.
- If the request fails, the dashboard opens without them and shows a notice that names the missing part.

## 10. Links

- A dashboard link, a panel link and a data link can use the variables of the dashboard. A tap on a value, a point or a
  table cell shows the links of its field.
- `var-<name>=<value>` in a link sets a variable, several times for several values. An ad hoc filter has the form
  `var-<name>=<label>|<operator>|<value>`, with the escapes `__gfp__`, `__gfc__` and `__gfh__`.
- `var-<name>=` without a value is an empty selection. A selection that the app writes into a link and reads again is
  the same.
- A variable with `skipUrlSync` and a constant are left out when the app writes a link.
- An address that is not HTTP or HTTPS does not open. Its link stays visible and is disabled, and it says why. This
  check runs after the variables are resolved.
- A value in the address of a link is encoded like `encodeURIComponent`, so it cannot add a parameter with `&`, `#` or
  `?`. This applies to dashboard links, panel links and data links. The other formats are encoded too, except for
  `queryparam`, `customqueryparam` and `percentencode`, which are already complete.
- Only the format `raw` puts the text of a value into the address as it is, because the author of the dashboard then
  wants several parts. A value that the dashboard does not offer (section 16) is encoded there too.
- In a card, a touch opens the panel, so the links are in the full-screen panel. The links of the panel have the same button
  as the ones of a dashboard, above the chart. A value with links has a mark, and a touch on it opens a sheet with its links. In a chart with a time axis,
  the values are below the chart, at the cursor or at the last time.
- A link to the same dashboard changes its values and goes back to it.
- An address of the server opens only after the user saw all of it. `addressOpener()` of `core:ui` is the one way to it,
  also for alerts, news, text panels and annotations. An address of a dashboard in the Grafana of the profile opens in
  the app, but one with `viewPanel` opens in the browser, because the app offers it for a panel that it cannot draw.
- All panels use one mechanism for the links of a value. `DashboardViewer.links` finds the value of each reference to the
  dashboard, with the period of the view, so a zoomed panel has its own period in them. These values stay next to the
  text of the author (`LinkValues`). When the user opens the links, `resolvedLinks` reads the text one time and takes
  each reference from these values, or from the value, its row and its series. It then checks the address. Grafana also
  replaces all names in one step when it opens a link. A value that looks like a reference, for example `${__value}`,
  thus stays as it is.
- `core:chart` gives a touch to the screen with `PanelTouch`: a value with links, or a link in the details of a row. The
  screen decides where it leads, so a table can open a dashboard in the app too.
- `${__value.text}` is the shown text with its unit, as in Scenes. In `__data.fields` the text of a cell has no unit.
- A calculated value has no row, so `__value.time` is empty and a reference to `__data` stays in the text.
- The place of a value in a large result is searched only when the user opens its links. The main thread otherwise reads
  the whole result for each move of the cursor.

## 11. Dashboard screen

- Nothing above the panels scrolls sideways. One filled button has the variables, and an outlined one has the links.
  `ButtonPair` places them in one row with the same height. The button of the variables takes the width that the other
  one leaves. If this is less than its text needs and less than 200 dp times the font scale, the buttons are below each
  other.
- The button of the variables shows the main value and the number of the other variables, for example
  `web-1:9100 + 4 more`. It opens the sheet "Variables".
- The main variable is the first query. After the queries come the custom variables and the text boxes, then the filters,
  then a data source, an interval or a switch, and a type that the app does not support is last. The reason is that a
  query finds its values in the monitored system, for example a host, so its value says what the panels show. A data
  source and an interval only say how the panels get it. Within one of these groups, the order of the dashboard decides.
  A variable with `hide` 3 is only the main one if there is no other. `List<ResolvedVariable>.summary()` has these rules.
- The button has no label, because the value of a query usually says what it is. A text that can belong to each variable
  has its label: "All", "None", "On", "Off", "Not supported" and a number of values or filters, for example
  `Host: All + 4 more`. If more than two values are selected, the button has their number and not the values, because
  `web-1, web-2 +1 + 4 more` has two numbers that look alike. A reader of the screen always gets the label.
- If there is only one variable, the button shows its label and value, for example `Job: node, grafana +3`, and opens its
  options directly. `hide` 1 leaves out the label there. A switch, filters and a type that the app does not support open
  the sheet, because they do not have exactly one page with options. The page of the options then has "Reset".
- `hide` 2 leaves the variable out. `hide` 3 puts it at the end of the sheet, because Grafana has it in a menu.
- The sheet has one row for each variable, with the label above the value. A tap opens the options, and a switch changes in
  its row. "Reset" is next to the X while a value is not the one of the dashboard. It removes the kept choices of the
  whole dashboard, so the sheet of a section does not have it. The sheet stays open after it.
- With a snapshot, the sheet opens and only shows the values. It says why they cannot change.
- The options have a page in the same sheet. A search field is at the top from 9 options on. It searches the text with the
  rules of the web interface, where the words can be in any order.
- With several values, each option has a checkbox. "All" is the first entry, and a line above the list shows the
  number of selected values. "Apply" loads the panels once.
- A text that is not in the list can be used as a value when the variable permits it. The sheet offers it as `Use
"..."`.
- The sheet shows the description of the variable below its title.
- An ad hoc filter has one row for each filter and one row "Add filter". The sheet asks for the label, the operator
  and the values, one after the other, with a search field.
- The rows of the filters have a remove action with a target of 48 dp. The sheet has the same action.
- On a wide window the sheets stay sheets with a limited width, because all other sheets of the app are.
- A choice in the sheet "Variables" goes back to the list, so the user can change several variables. The back
  gesture shows the page before it.
- The button shows if a variable loads or failed, also if it is not the main one, and a failed one goes first. Its
  spoken state names the variable. The row in the sheet has the same mark. The page of a failed variable names the reason and has "Try again",
  which asks for the dashboard and all options again. The values that the variable had stay usable.
- The screen shows each step of the resolution, so a panel only waits for the variables that it uses.
- A panel that a condition on its data hides stays in the queries, or no answer could show it again.
- The tabs of a dashboard have the primary look of Material, and tabs in a row or in a tab have the secondary one. The
  screen queries only the panels of the visible tab. The selected tab is kept as long as the dashboard is open.
- A notice above the panels names a layout or shared variables that the app could not read. A panel says if a filter is
  missing in its query, and the full-screen panel names the queries.

## 12. Kept choices

- The app keeps the values of the variables for each profile and dashboard. The values are in an encrypted file, as the
  snapshots are. The time range and the refresh interval are not kept, so that a dashboard never opens in the past by
  surprise. Grafana keeps the values only in the address of the page.
- The order of preference is: a link, the kept choice, the saved value of the dashboard.
- A link does not overwrite the kept choice until the user changes a value. `Dashboard.startSelection` joins both.
- A kept value that does not exist any more follows the rules of section 4. Only a value from a link and a new choice
  of the user count without being an option.
- The app deletes the choices of a profile when the profile is deleted, when its user signs out, and when it gets the
  address of another Grafana. A value can be the name of a host or of a tenant. No log line has a value.
  `EncryptedChoiceStore` is a `ProfileData` of [the base specification](../spec.md#47-data-of-a-profile), so each of
  these ends also reaches the choices. A session that ends by itself keeps them for the same user.
- A choice belongs to the user who made it, as a snapshot does. Another user of the same profile does not see it.
- An open dashboard also has an owner, which is the `ScreenOwner` of `core:auth`: the profile, the address of Grafana
  and the user. If another owner follows, `OpenDashboard.forget` removes its choices, its answers, its events and its
  open tabs from the memory. The values of the link that opened it stay, and the same user keeps the choices after a new
  login.
- The file keeps the last 100 dashboards of each profile.
- If the file cannot be read, the dashboard opens with its saved values. If it cannot be written, the log has a line
  without the value.

### Effects on other parts

- Snapshot: A snapshot has the values with which it was made, also the filters and the state of tabs. It shows them, and
  a change is not possible without a connection. [The offline state](offline.md) has the format and the rules.
- Log lines: The values of a detected field of Loki are parts of log lines, which the device must not store. They get
  into titles, queries and labels, so nothing of a dashboard with such a variable is stored: it has no snapshot and no
  kept choices, and a widget does not offer its panels.
- Shortcut: A shortcut opens the dashboard with the kept choices. Its ID does not change, because Android keeps it.
- Stat widget and chart widget: The last step of the setup shows the variables of the panel, with the kept choices as
  the start values. These are the ones in its queries, its title, the names of its values and its conditions, and the
  ones behind them. The step does not appear if the user can change none of them.
- The widget stores only the choices that differ from the dashboard, and only for these variables. A copy of a repeated
  panel keeps the value of the repeat in its key, so the setup does not offer this variable.
- Each change asks for the dashboard again, because another value can change the options and the panels. "Save" is off
  until the answer is there, and also if the panel does not exist with the chosen values.
- A widget from an older version has no choices and uses the values of the dashboard.
- A sign-out removes the widget from the file if it has own choices, and it then asks for its panel again. Without them,
  it would show other values than before and not say so. A deleted profile and another Grafana address remove the
  choices. The end of a session by itself changes nothing, so the next user of the profile gets the same widget.
- The file of the widgets is not encrypted. The setup says so when the user selects a value of a variable. With the app
  lock on, the widget shows no value and no variable.

## 13. Modules

`core:variableview` has the button and the sheet of the variables. It is a module of its own, because the setup of a
widget shows them too (section 12). The other parts are in these modules:

- `core:dashboard`: the model of the types, sections, tabs and filters, the interpolation, the order, the repeats, and
  the contracts `SourceVariables` and `ChoiceStore`.
- `data:grafana`: the v2 parser, the shared variables, the links of panels and fields.
- `data:prometheus`: `SourceVariables` with the filter for PromQL. It uses the parser of `core:query`.
- `data:loki`: `SourceVariables` with the filter for LogQL.
- `core:device`: `ChoiceStore` in the encrypted storage.
- `core:surface`, `surface`: the values of a stat widget or a chart widget and their setup step.
- `feature:dashboards`: the tabs, the menu of links and the changes that a sheet makes to the dashboard.

`SourceVariables` gives the options of a query, the labels, values and operators of a filter, and a query with its
filters. Each data source type has one implementation, which Hilt collects in a map. A new data source thus needs no
change in `core:dashboard`. The filter code is there and not in `core:dashboard`, because `core:query` already depends
on `core:dashboard`.

These rules keep the model small:

- The rows and tabs of a dashboard are one flat list. A `Row` has a `key`, and a row in another one has the key of that
  one as its `parent`. Code that only needs the panels thus works for each layout.
- A repeated row has one key for each copy. A `Panel` names its row with `section`, and `ResolvedDashboard.sections` has
  the variables that count there.
- Text, value and fields of an option are in `VariableOption`. The fields are one map from the path to the text.
- `VariableValue.Filtered` is the value of the ad hoc filters and of group-by. Links, kept choices and snapshots thus
  treat it as the value of any other variable.
- The parts of the model that came later have default values, and a key that no longer exists is ignored, so the app
  reads a snapshot of an older version.
- A transformation of a v2 dashboard has its ID in `group`. The parser puts it into the classic form.
- A query of a data source that the app does not know is sent with the values in all texts of its model. A value that
  the dashboard does not offer can only be a word there, and a variable with several values needs a format.
- `core:query` adds the filters to a PromQL query, because the parser is there. `data:prometheus` calls it. `core:logs`
  does the same for LogQL, and `data:loki` calls it.

## 14. Not included

- Scopes (`__scopes`). They are experimental and off in Grafana 13.4.
- The type `snapshot`, which exists only in a snapshot of Grafana itself.
- To edit, add or delete a variable of the dashboard.
- Variables of data sources other than Prometheus and Loki. The contract `SourceVariables` does not prevent them.
- The links of Grafana that open an editor or a plugin page.
- `conditionalRendering` of a single query in a v2 panel. The query runs.
- A custom variable whose whole JSON is the value of another variable.
- The format `json` as the default for a text panel with JSON code. The model has no language of the code.

## 15. Tests and test stack

The provisioned dashboards of `dev/stack/grafana/dashboards` have these files. Each variable has one panel with a text
that shows its value, so a test reads the resolved text and not the code.

- `variables.json`: each type, each `hide` value, static options, JSON options with fields, a custom value of "All"
  with a reference, a chain of three variables, a cycle, `regexApplyTo`, `refresh` on the time range, each function of
  Prometheus and a variable that fails.
- `filters.json`: an ad hoc filter with a group-by variable, a panel with a query that cannot be parsed and a panel with
  `$filters`.
- `repeats.json`: a repeated row with a repeated panel in it, both directions, `maxPerRow`, a variable without a value.
- `sections-v2.json`: the v2 form with tabs, a repeated tab, section variables, a section variable that hides a
  dashboard variable, and each condition.
- `loki-variables.json`: both functions of Loki, the values of a detected field and an ad hoc filter for Loki.

The stack also has:

- A second Prometheus data source `prometheus-b` with the same server, for a data source variable with several values.
- A shared variable for the organisation and one for a folder. The setup script creates them through the API as the
  administrator. The name of the object of a folder variable must be `<name>--<folder>`, or Grafana answers 400.
- The dashboard `dragoneye-shared`, which uses both. The setup script creates it too, because the provisioning from a
  file drops the annotation `grafana.app/useCrossDashboardVariables`.
- The smoke test reads each of these dashboards through both APIs, and it checks that the v2 answer has the section
  variables and the classic answer does not. This proves the facts of section 3 on the server.

Tests:

- The tests of `grafana/scenes` for the formats, the options, the order, the macros and the filters are ported. The
  tests for filters in PromQL and LogQL come from the two plugins, and the conditions from Grafana.
- `stackTest`: each variable of the dashboards above, the repeats, the sections and their conditions, a filter that
  changes the series of a panel, a group-by that changes the labels of the answer, and a Viewer login.
- `stackTest` sends each form of a query with a filter to Prometheus, and compares the series of each operator with all
  series that Prometheus has. For Loki, it counts the lines that each operator finds.
- A unit test counts the queries after a change of the time range, because only a fake shows a query that is not sent.
- Storage: a snapshot, a widget and a link from a version without these variables are read without an error.
- Screen images: the button with each state, the list with each type, the sheets with one and with several values, a filter in each step,
  tabs, a failed variable, a wide window, and a font scale of 200 percent.
- Speed: `ResolutionLoadTest` resolves a dashboard with 30 variables and 100 copies.

## 16. Security

- A value of a variable is data of the user. The app does not write it to the Android log. A log line has only the name.
- A value goes into a query only through a format or an escape. A test tries `"`, `'`, `\`, `}`, a backtick, a line end
  and `$` in a value.
- Free values: The dashboard offers the options of its variables, their saved values, "All" and the empty value. Each
  other value is free: a value from a link that is no option, a text that the user typed, and the text of a search
  (`$__searchFilter`). An option that is made from a free value is free too. The kept choices and a widget do not store
  the origin, because the app finds it out again from the options.
- Difference from Grafana: A free value never changes the structure of a query. `QueryWriter` is the only place with
  this rule. It reads the query from its start (`QueryPlace`) and knows for each reference if it is in a string, in a
  comment or outside of both. It knows PromQL, LogQL, and the math and SQL expressions of the server.
- In a string, a free value gets the escapes of that string, also with an explicit format such as `raw`.
- Outside of a string, a free value can only be a name, a number or a duration, such as `up`, `0.95` or `5m`. The
  formats that write their own quotes also work. For each other value the app does not send the query, and the panel or
  the variable names the variables. This also applies to a sign and to a text that the user typed, for example `-5` or
  `| json`. A number starts with a digit and has no exponent, so `.5` and `1e-5` are refused too. Such a value must be
  an option of the variable or its saved value in Grafana. To permit it for a typed value, the kept choices, the widgets
  and the links would need the origin of each value.
- The cost: a word can have a meaning in the query. `unless` between two selectors and `inf` as a limit keep the
  structure and change the result. The app does not have a list of such words, because they depend on the place and on
  the version of the server.
- In a comment, a quote does not keep a sign from ending it. A comment after `#` or `//` in PromQL or LogQL ends only at
  a line end, so a free value gets the escapes of a string there. A comment of SQL and one in `/*` of LogQL takes only a
  word, also from a format with quotes and from filters. PromQL ends a comment at a carriage return too, and LogQL only
  at a line feed.
- LogQL has the comments `//` and `/*`, which its documentation does not name. The scanner of Loki skips them. In `/*/`
  the last sign does not end the comment, neither in LogQL nor in SQL.
- A test writes random values of a text, a list, a filter and a group into queries of each language, and
  compares the strings, the comments and the brackets with the ones of a query with a value without special signs.
- Difference from Grafana: In the default format of Prometheus and Loki, a value that the dashboard offers also gets an
  escape for `"`, `'`, a backtick, `\` and a line end, also when the variable has only one value. Grafana leaves some of
  them, so there a value can end its string and change the query. The server reads the escape as the same sign, so a
  query that works in Grafana finds the same data. There are two exceptions, which are the price of the rule: an option
  that is a piece of LogQL needs the format `raw`, and a value for a regular expression in `"` must not have the escapes
  of the string itself.
- PromQL refuses `\"` between single quotes, so a `"` becomes `\x22` there.
- A string between backticks has no escapes. There, a value only loses its backticks, which become `\x60`. A regular
  expression still finds the backtick, and `|=` does not.
- An explicit format such as `${name:raw}` has no such escape for a value that the dashboard offers.
- A link is checked after its variables are resolved, so a value cannot change the address into `javascript:` or
  `intent:`.
- The regular expression of a variable, a condition, an override or a value mapping comes from the server and can be
  slow by mistake or on purpose. The app has its own engine for them with the rules of JavaScript, because the one of
  Java reads some patterns differently and nothing can stop it. An expression has 100,000 characters and 200 levels at
  most, and 16 MB for all texts of one calculation. One load of a dashboard has 10,000,000 steps, and 50 more for each
  sign of a text, which all its variables, conditions and copies share. There is no limit of time. At the limit, or if
  the app cannot read the expression, the variable fails and names it. A condition then hides nothing.
  `DashboardRegex.parse` is the only place that reads a regular expression of the dashboard.
- The functions of `DashboardViewer`, `VariableEditor` and `PanelReader` are `suspend` or give a flow, and they
  calculate on `CalculationThreads`. `CalculationThreadTest` calls each of them, because a large dashboard must not stop
  the screen.
- No regular expression of the server reaches `java.util.regex`. The patterns of the app itself do, and Android runs
  them with ICU, which refuses a brace that ends nothing and also reads letters outside ASCII for `\w`. A pattern for a
  name is therefore written as `[A-Za-z0-9_]+`, as Grafana reads it. The detekt rule `RegexForAndroid` finds the others.
  A text of the server with a repeat of parts, for example the options `a\,b`, is read sign by sign, because an
  expression needs a part of the stack for each repeat.
- `__user.email` goes only into a query or link that names it. The app shows the full address before it opens a link
  outside Grafana.
