---
title: Introduction
---

DragonEye is an Android app that shows the dashboards of a self-hosted Grafana
server with a Prometheus data source, and the alerts of its Alertmanager. It draws
the panels itself and does not contain a web view.

![A dashboard with a load value, a disk gauge and a CPU chart](images/introduction/dashboard.png)
![The alert list with one critical alert, one warning and one info](images/introduction/alerts.png)

The app can do the following:

- Sign in to Grafana with an OIDC provider, with a user and password, or with the
  token of a service account. See [Profiles and login](profiles.md).
- Show dashboards, change the time range and the variables, and zoom a chart. See
  [Dashboards](dashboards.md).
- Show the alerts, acknowledge them and silence them. See [Alerts](alerts.md) and
  [Silences](silences.md).
- Show when an alert fired in the past, if you run the relay. See
  [Alert history](alert-history.md) and [Relay](relay.md).
- Run PromQL and LogQL queries, and keep the ones that you need again. See
  [Query console](query-console.md) and
  [Query history and saved queries](query-history.md).
- Search the logs of a Loki data source. See [Logs](logs.md).
- Show the targets and the rules of Prometheus, and the state of the services. See
  [Targets and rules](targets-and-rules.md) and [Stack health](stack-health.md).
- Find the cause of a problem with an AI model that you choose, and suggest a change that you
  confirm. This is off by default. See [Assistant](assistant.md).
- Let the assistant investigate a new alert, and see in the notification whether you have to step in.
  See [Investigation of new alerts](alert-investigation.md).
- Notify you of a new alert while the app is closed, and acknowledge or silence it
  from the notification. See [Notifications](notifications.md).
- Show the number of firing alerts and the values of a panel on the home screen. See
  [Widgets, tile and shortcuts](home-screen.md).
- Show the alerts on a watch with Wear OS, and acknowledge or silence them there. See
  [Watch](watch.md).
- Keep the last alerts, silences and starred dashboards for a time without a connection. See
  [Without a connection](offline.md).
- Tell you about a new version, if you permit it to ask GitHub. See
  [Install and update](install.md).
- Lock itself with the fingerprint, the face or the screen lock of the phone.
- Show its texts in English or German. See [Appearance and language](appearance.md).

A new alert reaches the phone within seconds if you run the relay and use a push
service. Without the relay, the app asks Alertmanager every 15 minutes or less often.
See [Background updates](background-updates.md).

The app needs Android 16 or later. See
[Install and update](install.md) for the two flavors and the sources of a release. The plan for the other
parts is in the
[specification](https://github.com/dr460nf1r3/dragoneye/blob/main/docs/spec.md).
