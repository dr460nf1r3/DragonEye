# Introduction

DragonEye is an Android app that shows the dashboards of a self-hosted Grafana
server with a Prometheus data source. It draws the panels itself and does not
contain a web view.

As of December 2026 the app can do the following:

- Sign in to Grafana with an OIDC provider, with a user and password, or with the
  token of a service account. See [Profiles and login](profiles.md).
- Show dashboards, change the time range and the variables, and zoom a chart. See
  [Dashboards](dashboards.md).
- Keep the last data of starred dashboards for a time without a connection.
- Lock itself with the fingerprint, the face or the screen lock of the phone.

Alerts, silences, the query console and push notifications are planned and do not
exist yet. The app can already store the Alertmanager data source in a profile, but
does not use it.

The app needs Android 16 or later. There is no release to install, so you must
build the app yourself, as described in
[Development environment and test stack](development.md). The plan for the other
parts is in the
[specification](https://github.com/dr460nf1r3/dragoneye/blob/main/docs/spec.md).
