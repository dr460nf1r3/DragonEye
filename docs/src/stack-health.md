# Stack health

The stack health shows if Grafana, Prometheus, Alertmanager and the
[relay](relay.md) of the active profile work. It has one card for each service. If
the profile has no data source for Alertmanager or no relay URL, there is no card
for it. To open it, use the menu at the end of the top bar of the alerts or of the query
console.

The summary at the top has the number of problems and the time at which the app
read the values. A service with a problem is above the others, and its problems
have a coloured background.

![The stack health with one problem. The card of Prometheus is at the top, because one of five targets is down](images/stack-health/target-down.png)

The app reads the values when you open the screen, and again when you come back to
it. To read them again, tap _Check again_ or pull the screen down. The old values
stay until the new ones are there. The app does not check the services in the
background.

## Values

| Service      | Values                                                                                                              |
| ------------ | ------------------------------------------------------------------------------------------------------------------- |
| Grafana      | Version, state of its database                                                                                      |
| Prometheus   | Version, uptime, targets that are down, rules that fail, configuration, retention, storage size, active series      |
| Alertmanager | Version, uptime, cluster and the addresses of its members, configuration, failed notifications in the last 24 hours |
| Relay        | Version, uptime, last webhook of Alertmanager, registered devices                                                   |

The uptime is the difference between the start of the service and the clock of the
phone. If the clock of the phone is wrong, the uptime is wrong as well.

Prometheus calculates the number of failed notifications from its samples, so the
number is not exact.

## Problems

These are the problems that the app counts:

- A service does not answer, or Grafana cannot use its database.
- Prometheus or Alertmanager could not load its configuration. The service still
  runs with the older one, and the card shows how old it is. The log of the service
  has the reason.
- The storage of Prometheus was damaged since its start.
- A target is down. _Show targets_ opens the
  [targets](targets-and-rules.md) that are down.
- The last evaluation of a rule failed. _Show rules_ opens the rules that
  fail.
- The members of the Alertmanager cluster are not connected yet. This is normal for
  a short time after a start.
- Alertmanager could not send a notification. The card has the number for each
  integration, for example `webhook` or `email`.
- The last run of a background task of the relay failed. The card has the name of
  each task: `comparison` is the comparison with Alertmanager, and `cleanup` deletes
  old alerts and devices. The problem disappears after a run that succeeds. The log
  of the relay has the reason.

If the app cannot read one value of a service that answers, the card shows the
error, but the summary does not count it. The summary then says that the app could
not read all values.

## Missing values

_Not permitted_ means that the server refused the request. The card shows the
reason of the server. The relay does not use the login of Grafana, so for the relay
you need to enter its access token in the profile.

_Not available_ means that the service does not give the value:

- Grafana does not forward the metrics of Alertmanager. The app asks Prometheus for
  the configuration and the failed notifications, so Prometheus must scrape
  Alertmanager. Without this, only the version, the uptime and the cluster are
  there.
- A relay that is older than the app does not give its status. Update the relay.

If the card of Grafana shows _Hidden by Grafana_ as the version, the configuration
of Grafana hides the version from the app.

If the login has ended, the summary has a button to sign in again. If Android
blocks the local network, it has a button for the permission.
