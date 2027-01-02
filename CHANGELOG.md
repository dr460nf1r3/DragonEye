# Changelog

<p align="center">
<img src="https://raw.githubusercontent.com/dr460nf1r3/dragoneye/main/app/src/test/screenshots/LauncherIcon.png" alt="The logo of DragonEye" width="128">
<br>
<a href="https://dr460nf1r3.github.io/dragoneye/">User documentation</a>
</p>

All notable changes to DragonEye.

## [1.0.0] - 2027-01-02

### Features

- The assistant can investigate each new alert, and the notification then says if you must step in or if the alert can be silenced. It is off until you turn it on for a profile, and has a lowest severity and a limit for each hour
- A tap on such a notification opens the verdict with the alert, the sources and a chat for more questions
- The assistant can suggest an annotation with the cause of a problem, for a panel, a whole dashboard or without a dashboard. The app writes it only after your tap
- The app can be translated into more languages on Hosted Weblate

### Bug fixes

- Dashboards in the new format of Grafana show their annotations
- A panel without a saved size has the same size as in Grafana

## [0.4.0] - 2026-12-31

### Features

- An AI assistant finds the cause of a problem with the alerts, metrics, logs and dashboards of a profile. It is off until you connect a model with your own server and key
- The assistant can suggest a silence, an annotation or another change, and the app carries it out only after your tap
- The alert list can show the alerts of all profiles, below the name of each profile
- Several alerts can be selected with a long touch, and acknowledged or silenced together
- A silence can start later, and a pending silence can change its start
- A silence can be saved as a template with its matchers, duration and comment
- The dashboard list has a section with the dashboards that you opened last
- The address of a dashboard or a panel can be shared with DragonEye from another app, and opens with its variables and time
- A table in full screen can be sorted by a column and filtered by text and values
- A panel can be shared as an image, a table also as CSV, and an alert as text
- The detail of a log line opens the lines before and after it
- A widget shows the chart of a time series panel on the home screen
- Dashboards show the panels for a list of annotations and for a table of logs
- The links of a histogram and of a heatmap open
- The app contains a recorded profile, so Android can prepare the way to the first dashboard before the first start
- The relay is available as a container image for amd64 and arm64

### Bug fixes

- A silence of one alert leaves out the other firing alerts that have the same labels and more
- A silence or another change ends also if you close its screen, and a message appears if it failed
- A chart keeps its height when its annotations arrive
- The offline view has the current annotations and alert states after a refresh in the background, and also their notices
- With more alerts than Prometheus gives in one answer, the firing ones are no longer missing
- A value that looks like a variable stays as it is in the link of a panel
- The app revokes a login also if the phone could not read it at the sign-out
- A profile keeps its input and its session if the phone cannot save a new address
- Encrypted data whose key is lost can be deleted in the profile, without a loss of the profiles
- UnifiedPush works again after the phone lost its key
- Names that differ only in hidden or imitated letters, or after the part that is visible, look different
- With TalkBack, all calls of a flame graph can be reached
- The watch shows no button without its label at the edge
- After an action that was interrupted, the watch asks for the state again until the result is certain
- The watch gets an update that it missed also after the phone app ended
- The watch gets no text with the address of the server, also not in another spelling

## [0.3.1] - 2026-12-30

### Bug fixes

- The watch complication sends one simple content to the watch face, because its timeline probably caused a crash of the watch face
- The top bar keeps its colour after a pull to refresh
- The status of the live log tail stays on its line, with shorter texts
- A widget and the watch remove a value that the server refuses or does not find, and no longer show it as an old one
- Hidden signs in the labels of alerts, silences, rules and targets are visible as their numbers
- A notice says if an annotation query of a dashboard runs without a filter that you chose
- In German, an age inside a sentence starts with a small letter

## [0.3.0] - 2026-12-30

### Features

- The log screen shows new lines live, with a _Live_ button next to the period
- The query console shows LogQL queries as a graph or a table, with completion of labels, values and functions
- The log screen and the query console open a query in each other if it belongs there
- A backup in one file with the profiles, their logins, the saved queries and all settings, encrypted with a password by default
- A backup can be restored in the settings or on the first page of a new installation
- With two or more profiles, a button in the list of dashboards switches the profile
- The watch app shows the alerts of all profiles in one list
- The watch complication has a ring in the colours of the severities, and a wide type with the name of the worst alert
- The watch app and its tile show the same shape for each severity as the phone
- Input fields are filled and have round ends
- Buttons, chips, labels, cards, dialogs and error messages have the same look on all pages
- The main button of a form or a sheet is large and has the full width
- The button that deletes something in a dialog is red
- With TalkBack, a query in the history shows the name of its swipe action

### Bug fixes

- The silence button of an open alert has the colour of the text around it
- Icons in buttons have the same size and the same gap to the text
- TalkBack reads the text of an error together with its input field
- The cards of a dashboard keep their stored data while it loads again, with one loading indicator at the top

## [0.2.0] - 2026-12-30

### Features

- All pages have the same title bar, and all sheets have a close button
- Menus are rounded groups with icons
- Number cards of a dashboard are two per row on a phone
- The variables of a dashboard are in a sheet with one select for each variable
- The DragonEye theme has the amber and brown of the documentation
- The redirect URI of an OIDC profile can have two slashes, which GitLab needs

### Bug fixes

- A touch on a group of notifications opens the alerts of the right profile
- Charts keep the time below the finger while they move
- Bar gauges and tables show all bars and columns on a phone
- A swipe in a table does not move the page
- A tap on the toolbar of a dashboard does not open the panel behind it
- Icons and switches are in the middle of their row
- The buttons below a chart have the same width

## [0.1.0] - 2026-12-29

The first release. It needs Android 16 and Grafana 13.

### Features

- Dashboards of Grafana with native panels and variables
- Alerts of Alertmanager, which you can acknowledge and silence
- Notifications through FCM, UnifiedPush or polling
- Query console for PromQL with a history and saved queries
- Logs of Loki with filters
- Annotations and alert states on charts, and new annotations from the phone
- Scrape targets, rules and the health of the stack
- Login with OIDC, with a Grafana user, or with a service account token
- Offline view of starred dashboards, alerts and silences with the age of the data
- App lock
- Widgets, a Quick Settings tile and app shortcuts
- Watch app and tile for the alerts, with the flavor full only
- Relay service that sends the alerts of Alertmanager to the phones of several users
- Daily check for a new version, if you permit it
