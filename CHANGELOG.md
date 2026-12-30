# Changelog

<p align="center">
<img src="https://raw.githubusercontent.com/dr460nf1r3/dragoneye/main/app/src/test/screenshots/LauncherIcon.png" alt="The logo of DragonEye" width="128">
<br>
<a href="https://dr460nf1r3.github.io/dragoneye/">User documentation</a>
</p>

All notable changes to DragonEye.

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
