# Changelog

<p align="center">
<img src="https://raw.githubusercontent.com/dr460nf1r3/dragoneye/main/app/src/test/screenshots/LauncherIcon.png" alt="The logo of DragonEye" width="128">
<br>
<a href="https://dr460nf1r3.github.io/dragoneye/">User documentation</a>
</p>

All notable changes to DragonEye.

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
