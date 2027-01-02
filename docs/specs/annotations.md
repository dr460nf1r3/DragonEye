# Annotations and alert state changes on charts

A chart of a dashboard shows the annotations of Grafana and the times at which its alerts were pending or firing. The
user can add an annotation on the phone.

## 1. Decisions

- The alert states come from the series `ALERTS` and `ALERTS_FOR_STATE` of Prometheus.
- The alert rules of a chart are the ones that read the same series as the chart (section 5).
- The annotations come from the annotation queries of the dashboard, also from the built-in one.
- To create an annotation, the user holds a finger on a full-screen chart. The annotation has a text, tags and a time or
  a time range.
- The user can edit and delete only own annotations.
- Grafana decides about the permission. The app reads the answer of Grafana and does not guess it from the role.
- A failed annotation query or alert query never hides the data of a panel.
- A starred dashboard keeps its annotations and alert states for the offline view.

## 2. Reference sources

- `grafana/grafana` 13.4.0, AGPL-3.0: The marker geometry of `AnnotationsPlugin.tsx`, the migration of old queries,
  the colours of the alert states and the annotation API.
- `grafana/scenes` 9.3.0, Apache-2.0: The panel filter and the removal of duplicates, with their tests.
- `grafana/grafana-prometheus-datasource` 13.2.5, AGPL-3.0: The change of samples into annotations, with its tests.
- `prometheus/prometheus`, Apache-2.0: The labels and values of `ALERTS` and `ALERTS_FOR_STATE`.

Section 9.5 of the base specification applies to each ported file. The rule that finds the alerts of a chart is
own code, because Grafana only links its own alerts to a panel.

## 3. Annotation queries

- The dashboard parser reads `annotations.list` of the classic schema. A dashboard of schema v2 needs no parser of its
  own, because the classic API of Grafana converts it.
- If the list has no built-in query, the app adds "Annotations & Alerts" as Grafana does.
- The app runs these queries:
  - The Grafana source with the type "dashboard": the annotations of this dashboard.
  - The Grafana source with the type "tags": annotations of the organisation. The variables in the tags are replaced,
    and a variable with several values gives several tags. A query without a tag is not run. Section 6 of
    [variables](variables.md) has the rules for all queries.
  - A Prometheus query of the data source of the profile.
- The Grafana source has the UID `grafana` and the name `-- Grafana --`. A query can name it by one of them, as a text
  or as the `uid` of an object, or by the type `grafana` or `datasource` without a UID. Grafana 13.4 finds it the same
  way.
- The Grafana source uses `GET /api/annotations` with `from`, `to`, `limit`, `tags`, `matchAny` and `dashboardUID`.
- A Prometheus query uses `POST /api/ds/query`, as a panel does. A sample above 0 is active, and active samples that
  are not farther apart than the step become one range. The formats for title, text and tags are applied.
- An expression such as `up == 0` returns the value 0 and thus shows nothing. Grafana has the same behaviour. The user
  documentation names `up == bool 0` as the form that works.
- The app does not run a query of another data source or a "time regions" query. A notice names each such query.
- The limit is the limit of the query, or 100, and never more than 1,000. Grafana returns the newest annotations and
  does not say that others are missing. If an answer has as many annotations as the limit, the app shows a notice. The
  same maximum and the same notice apply to a Prometheus query, of which the app keeps the newest annotations.
- A Prometheus query that cannot have an ad hoc filter runs without it, and a notice says so. It can be there together with
  the notice of the limit. If the query fails, only the failure is there.
- The panels, the annotation queries and the alert states share 4 permits, so a dashboard never has more than 4 queries
  at the same time.
- A query applies to all panels, to the selected ones or to all except the selected ones. An annotation that belongs
  to one panel is only on this panel, and one that belongs to no panel is on all.
- A copy of a repeated panel uses the panel ID of its original.
- The queries run one time for each refresh of the dashboard, not for each panel. A full-screen chart runs them again
  for its own time range after a zoom.
- The filter for the panel of an annotation applies only to the "dashboard" query, as in Grafana. An annotation that
  two queries return is shown one time. If it has no ID, as each one of Prometheus, all its content except the colour is
  compared.
- A Prometheus query of another data source than the one of the profile counts as a query that the app does not run.
- The events use the time range of the dashboard, also on a panel with a relative time of its own, as in Grafana.

## 4. Drawing

- Time series and state timeline panels show annotations, on the dashboard and in full screen.
- A point is a dashed vertical line and a triangle at the time axis.
- A range has a line at each end, a light area between them and a bar at the time axis. A short range has a bar of at
  least 5 dp, so it stays visible.
- The lines and areas are behind the data. The markers are in a strip between the plot and the time labels.
- The strip is there from the first picture of a chart that can have events, because the events arrive after the data and
  the plot must not move then. It is always 20 dp high, also if a movement of the chart changes which markers it has.
- `chartsWithEvents` in `core:dashboard` decides which charts can have events. An annotation query that is on selects the
  chart, or the alert states are on and the chart has a query of Prometheus. The other charts have no strip.
- The colour comes from the query. The app only takes its hue, and a grey is neutral. An annotation thus never looks
  like a severity.
- A state timeline fills the plot with blocks, so it has the lines above them, with an edge, and no areas.
- An alert state has its own place in the lower part of the strip, so it cannot be mistaken for an annotation:
  - Firing is a filled bar with the severity mark, and a light area behind the data.
  - Pending is a bar with an outline only and has no area.
  - Two alerts at the same time are one bar, because a place for each alert needs too much height. Firing goes before
    pending, and then the highest severity counts.
- The app prepares the marks one time for each refresh, on the threads for calculations. Until then the chart has the
  marks of the refresh before. A movement of the chart only selects from them, because it runs for each frame.
- The chart has at most one mark of a kind for each place on the pixels. Of two alerts at the same place, the worst one
  is visible. The places and the shapes are calculated before the drawing, which allocates no list and no path.
- The severity is one that the look of the app knows. An alert that is shorter than a pixel keeps its place in the
  order, so a short critical alert is visible in a long warning.
- A card has no gesture for a marker, because a tap on a card opens the panel.
- In full screen, a tap on a marker opens a sheet with all annotations and alerts at this place. The touch target is
  48 dp high. If markers are closer together than 48 dp, the sheet lists all of them.
- The sheet is a lazy list of at most 100 events. If there are more, it has the alerts that fire now, the other active
  ones and then the newest events, and its last line says how many are missing.
- The sheet shows the text, the tags, the time and the author. For an alert it shows the name, the severity, the
  state, the times and the labels that differ between its instances.
- The text of an annotation can contain HTML. The app shows it as plain text, with the address of an HTML link behind
  its words. A complete `http` or `https` address opens after the confirmation of `core:ui`, as each address from a
  server (section 4.3 of the specification).
- The cursor legend names the annotations and the alerts at the time of the cursor.
- The text alternative of a chart says how many annotations it has, and which alerts were firing. The markers have
  one accessibility action in full screen, which opens the sheet with all visible events. The key `E` does the same.

## 5. Alert states

### Which rules belong to a chart

The app reads the rules with `GET /api/v1/rules?exclude_alerts=true` when the dashboard opens, and again after a
refresh when they are older than one minute. It parses the expression of each rule and each Prometheus query of the
panel with the PromQL parser of `core:query`. The variables of the panel query are replaced first.

A selector is a metric name with its label matchers. A rule belongs to a panel if one selector of the rule and one
selector of the panel fulfil both conditions:

1. They have the same metric name.
2. No label has matchers that exclude each other. These pairs exclude each other:
   - `=` with two different values.
   - `=` and `!=` with the same value.
   - `=` with a value that `=~` does not match, or that `!~` matches.

Two regular expressions for the same label never exclude each other, because the app does not compare them. The rule
also ignores the functions of the two expressions. A comparison of them would show fewer wrong alerts and miss more.

If a metric name is the name of a recording rule, the app also uses the selectors of that recording rule. It follows
such names to a depth of 5 and visits each rule one time. The recording rule can read more series than the panel shows,
so the app keeps the selector of the panel next to each selector that it found this way.

A series of `ALERTS` is then dropped if one of its labels contradicts a matcher of the panel. A chart of one instance
thus does not show the alert of another instance. A label that the alert does not have contradicts nothing. If a
recording rule is between the panel and the common metric, a contradiction with the selector of the panel also counts.

### Where the rule is wrong

It shows an alert too many:

- When the rule and the panel use the same metric for another purpose. An alert on `up` appears on each chart of `up`.
- When the shared metric is only the divisor or a filter of the expression.
- When two regular expressions have no value in common.

It misses an alert:

- When the rule has no metric, for example `vector(1)`, or has a pattern for the metric name.
- When the rule uses another metric for the same cause.
- When the panel uses another data source than the Prometheus of the profile.

The sheet of an alert shows the expression of its rule, so the user can see why the alert is on the chart.

### Reading the states

An alert that fires now is never missing and never shown as ended. These rules follow from it:

- The app reads the states until the end of the range or until now, whichever is earlier. Now comes from the clock that
  Hilt provides. A range that starts after now sends no request.
- Each rule group has its own step, because two groups can have different evaluation intervals. The step is the longest
  one of the evaluation interval, the time of one dp of the chart and 1 second. Groups with the same step share their
  queries.
- A range query reads the states: `max_over_time(ALERTS{alertname=~"<names>"}[<step>])`. The names are escaped. The
  window is as long as the step, so each sample is in one window, also a firing that is shorter than the step.
- The steps are aligned to multiples of the step, so a refresh does not move an old state. The last step can thus be
  after now, and its window still has the newest sample.
- A second range query reads `max_over_time(ALERTS_FOR_STATE{...}[<step>])`, whose value is the time at which the alert
  became active. It gives the exact start of the pending state.
- A last instant query reads `ALERTS` at the end. Only this query decides whether an alert is still active. The range
  query cannot, because its last window also has alerts that ended in it. If the range ends less than 1 minute before
  now, or later, the query has no time, so the clock of the server counts and a wrong clock of the phone does not hide
  an alert.
- Prometheus forgets a sample after 5 minutes by default, but a server can have a shorter time. For rule groups with an
  interval of more than 1 minute, the instant query also reads the last interval and 10 seconds more.
- An active alert ends at the end of the answer, not at the end of the chart. The time after now stays empty. The sheet
  says "still active at" and this time.
- The start of the firing state is exact only if the rule does not wait. Otherwise it is the active time plus the
  waiting time if this is in the step, or exact to one step.
- An alert that already fires at the first step began earlier. Its start is then the active time plus the waiting time
  of the rule. If this time is not known or is later than the first step, the sheet says "Since before" and the time of
  the first step.
- The states are read for all charts of the dashboard, not only for the visible ones. Scrolling thus sends no request.
- A series belongs to a rule when it has the name and the fixed labels of this rule. A label with a template has no
  fixed value and is not compared. If several rules fit, the series belongs to the one with the most fixed labels, and
  then to the one with the longest step. It is thus never shown two times.
- One request returns at most 500 series, and a chart has at most 1,000 states: the ones that fire now, then the other
  active ones and then the newest. Above one of these limits the app shows a notice that alerts are missing.
- Prometheus chooses the series of a cut answer, so the app decides which ones it can lose:
  - The instant query sorts with `sort_desc`, and a firing alert has a higher value than a pending one. The limit thus
    removes the pending ones first. This needs no further request.
  - If the range query is cut, the app asks two more range queries, for the states and the starts of the alerts that fire
    at the end. They use `and ignoring(alertstate)` with a selector at `@ end()`, which Prometheus has since version
    2.33. A stack with fewer alerts never gets these queries. If they fail, the firing alerts are still there from the
    instant query, and the sheet says "Since before".
- An alert that fires now can thus only be missing if more than 500 alerts fire at the same time, and the notice is there
  then. An alert that waits, or one that fired before, can be missing above 500 series.
- An alert that starts and ends between two evaluations has no sample and does not appear.
- The app only knows the rules that Prometheus has when it reads them. A rule that was deleted or renamed has no states
  in the chart.
- If the rules come from a ruler that does not write `ALERTS` to the queried server, no state is shown.

## 6. Create an annotation

- The gesture exists only in full screen, because a card scrolls and opens the panel.
- Hold a finger on the chart and lift it without moving. The sheet "Add annotation" then opens with the time under the
  finger. It does not open during the hold, because a movement after the hold moves the cursor. This time is not moved
  to the nearest sample. The phone gives the haptic feedback of a long press.
- During a hold and move, the cursor follows the finger and the phone gives a tick for each value. When the finger is
  lifted, the cursor legend has the button "Add annotation". It proposes the range from the start to the end of the
  movement. The next place of the cursor removes the range and the button.
- The movement starts when the finger leaves the touch slop of Android. Below it, the gesture counts as a hold.
- The key `A` and an accessibility action open the same sheet at the cursor, or in the middle of the chart when no
  cursor exists.
- The sheet has the text, the tags and the time. A switch adds an end time. The text is required, and the end cannot
  be before the start.
- The switch proposes an end 15 minutes after the start.
- Tags are chips. The app proposes at most 6 tags that Grafana has (`GET /api/annotations/tags`). If this request fails,
  the form works without them. A tag that is still in the text field when the user saves is part of the annotation.
- The annotation belongs to the dashboard and the panel. The form does not create annotations of the
  organisation. Only a [suggestion of the assistant](ai-assistant.md#suggest) can have no panel or no dashboard.
- `dashboardUID` and `panelId` of the request say what the annotation belongs to. Without `panelId` it belongs to the whole
  dashboard, and without both to the organisation. Grafana needs `annotations:create` for the dashboard or for
  `annotations:type:organization`. By default an Editor has the second one and a Viewer does not.
- The app sends `POST /api/annotations`, shows the annotation and offers "Undo", which deletes it again.
- When the user closes the sheet before the answer, an error appears as a snackbar. A result never changes a sheet that
  the user opened later, because each change has a number that its sheet keeps.
- A change continues when the user leaves the full screen, as an action for an alert does. The dashboard then shows the
  result as a snackbar with "Undo" and reads the annotations again. If the user also leaves the dashboard, no message
  appears.
- If Grafana accepts a write and the app cannot read the answer, this counts as a lost answer.
- A creation, a change and a deletion are writes, so the app never sends them again itself. If the answer got lost, the
  charts read the annotations again. The form of a new annotation then says that it may be saved or not, and "Save" has
  no function, because a second request could make a second annotation. A change and a deletion can be repeated, because
  they have the same result again. An undo without an answer is a message without a button.
- The sheet stays open with its content when the request fails, and shows the reason. The app does not repeat the
  request by itself and does not store it for later, because the annotation could then exist two times.

The app offers the function only when all of these are true. Otherwise a hold only moves the cursor.

- The dashboard is live and not a snapshot.
- Grafana permits it: `meta.annotationsPermissions.dashboard.canAdd` of `/api/dashboards/uid/<uid>` is true. By
  default a Viewer can only read, and a user that can edit the dashboard can write.
- The built-in query of the dashboard is on. Without it, the new annotation would not appear. Grafana has the same
  rule.

The permission is read from the classic answer, because the newer dashboard API does not have this field.

## 7. Edit and delete

- The sheet of an annotation has "Edit" and "Delete" when the annotation has an ID, belongs to this dashboard and has
  the login of the user, and when Grafana permits it (`canEdit`, `canDelete`).
- Grafana lets each editor of a dashboard change all its annotations. The app limits this to the own ones, because a
  phone is used to correct an own note and a wrong tap must not remove the note of another person. The annotation of
  another person can be changed in Grafana.
- "Edit" opens the sheet of section 6 with the content of the annotation.
- The app sends `PATCH /api/annotations/<id>` with the changed fields only. A text that another person changed in the
  meantime is thus not lost when the user only changes the tags.
- When the user removes the end time, the app sends the start as the end. Grafana ignores an end of 0 in an update.
- "Delete" needs a confirmation in a dialog. It has no undo, because a new annotation would have another ID.
- An annotation without an author is read-only. Grafana returns the login of a service account, and it is the login of
  `/api/user`, so a profile with a token can also edit its own annotations. A `stackTest` proves this.

## 8. Switches

- The menu of a dashboard has "Annotations". It opens a sheet with a switch for each annotation query that is not
  hidden, and the switch "Alert states". Grafana shows the same queries above the dashboard.
- A switch starts with the value of the dashboard. "Alert states" starts on.
- A change is valid while the dashboard is open and is not saved, as for the time range. A query is known by its name.
- The notices of sections 3 and 5 are in this sheet. The menu entry has the mark of the worst one.
- The offline view of a dashboard has this menu entry only if its events have a notice. The sheet then has the notices and
  no switch, because the events are fixed.

## 9. Modules

- `core:dashboard`: The annotation query, `ChartEvent` for an annotation or an alert state, the contracts
  `AnnotationSource`, `AnnotationEditor` and `AlertStateSource`, the panel filter, the snapshot field.
- `data:grafana`: The parser, the permissions, the annotation API, also for the annotations list, the Prometheus annotation query.
- `core:query`: The selectors of an expression and the rule of section 5.
- `data:prometheus`: `AlertStateSource`, which reads the rules and `ALERTS`.
- `core:chart`: The strip, the lines and areas, the marker target, the hold gesture.
- `feature:dashboards`: The sheets, the switches and the state of the screen.
- `testing:fakes`: A fake for each contract.

The events are a flow of their own next to the panel results. A chart thus draws its data first and the events when they
arrive. One round of requests gives one result with the annotations and the alert states. A query that fails gives a
notice and no events. A round with a failure does not change the snapshot, except for a denial.

A full-screen chart keeps its own events and does not replace those of the dashboard. A zoom asks one time for its
period. The width of the pane sets the step, so two charts of one dashboard have the same states.

Grafana has a newer annotation API behind a feature flag that is off in 13.4. Only `data:grafana` knows the annotation
API, so a change to the newer one stays in this module.

The snackbar for a change and its "Undo" is `NoticeEffect` of `core:ui`, which the silences also use.

## 10. Snapshots

- The snapshot of a starred dashboard has a field with the events of its panels.
- For an annotation it contains the start, the end, the title, the text, the tags and the colour.
- For an alert it contains the start, the end, the name, the severity, the state, whether the start is known and whether
  it was active at the end.
- It contains nothing else. The author, the ID, the dashboard and the panel of an annotation are missing, because the
  offline view cannot change it. The labels and the rule of an alert are missing, because they show the monitoring.
- The snapshot also contains the notices about the events: a query that the app does not run, an answer with as many
  annotations as the limit, a missing filter, and missing alerts. The answer for one panel in full screen only adds
  notices, because it does not speak for the other panels.
- The notice of a denied query is not kept. The offline view then has no events of this query and does not say why.
- If the events do not fit into the size limit, their notices are left out too.
- The refresh in the background reads the events too ([Offline state](offline.md#refresh-in-the-background)).
- If a query of a round fails, the snapshot keeps its events and its age. A panel result that is saved before the events
  arrive also keeps them.
- If Grafana denies a query, its kept events are deleted, because the user must not see them any more.

## 11. Not included

- The state history of alerts that Grafana manages.
- Annotation queries of data sources other than Grafana and the Prometheus of the profile, and "time regions".
- A change of the annotation queries of a dashboard. It would change the dashboard, which is out of scope.
- The options "multi-lane" and "clustering" of the annotations of a panel, and marks with a value range.
- Annotations on other panel types, in the query console and in a widget. The annotations list is a panel type of its own
  ([Panel types](panel-types.md#annotations-list)).

## 12. Tests and test stack

- The stack has the dashboard `annotations.json` with the built-in query, a tag query, a Prometheus query with
  `up == bool 0`, a query for one selected panel and a query of an unsupported type.
- `scripts/stack-accounts.sh` creates known annotations through the API, because Grafana cannot provision them: a
  point, a range, one on a panel and one of the organisation with a tag. A restart does not create them again.
- `rules.yml` has the alert `Blinking`. It depends on the metric `up` of Prometheus and on the clock, waits 10 seconds,
  then fires. It is active in each even minute of the clock and gone in each odd one. The times of both states are thus
  known. Its severity is `info`.
- Unit tests:
  - The rule of section 5, with one test for each pair of matchers and each wrong result that the section names.
  - Samples to ranges, with a gap, a missing end and an alert that is shorter than the step.
  - The parser, the panel filter and the ported tests.
  - A snapshot of an earlier version.
- Gesture tests: hold and lift opens the sheet, hold and move only scrubs, one finger pans, two fingers zoom, and a
  chart without permission does not react to a hold.
- `stackTest`: the annotations of each query, create, edit and delete as an Editor, the refusal for a Viewer, the
  permissions of each role, and the pending and firing ranges of `Blinking` and `TargetDown`.
- The smoke test checks `POST /api/annotations` as a Viewer (status 403) and `ALERTS` through the data source proxy.
- Screen images: points and ranges, firing and pending, both together on a card and in full screen, the sheets, a dark
  theme, a large font.

## 13. Security

- The text and the tags of an annotation come from other users. The app shows them as plain text and opens only `http`
  and `https` links, after a confirmation.
- `serverLine` and `serverText` of `core:model` clean each name and each text from a server. They remove the characters
  that control the direction and the other ones that nobody can see. The set of these characters is `HIDDEN_SIGN`. A
  name of which nothing is left is shown as `�`. A name or a tag has at most 100 characters, and a name with
  right-to-left letters is isolated from the sentence around it. A text has at most 4000 characters. The changelog of a
  new version uses `serverText` too.
- The HTML parser of Android runs on another thread, and only for a text that has a known HTML tag. A text such as
  `<none>` thus stays as it is.
- The app does not write a text, a tag or the name of an alert to the Android log.
- The answer of Grafana has the e-mail address and the picture address of the author. The app does not read them.
- The snapshot is encrypted and behind the app lock.
- Creating, editing and deleting need no unlock, because they do not change the monitoring. Grafana checks each
  request.
