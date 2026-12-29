# The remaining items

Follow-up 9. These items have no full specification. Each one gets its own file before its work starts.

- Grafana-managed alerts: the rules of Grafana, their state history and the internal Alertmanager. The test
  stack has no such rules, so it needs them first.
- Logs: live tail through the WebSocket of Loki, and LogQL metric queries as charts in the query console.
- Links to Grafana Explore.
- On-call: critical alerts that pass Do Not Disturb with the system permission for this, and an escalation when nobody
  acknowledges an alert.
- Wear OS 7: the Wear Widget, when its library is stable.
- OIDC at the relay, when a released Authelia version has the fix that [relay-users.md](relay-users.md) names.
- Gradle dependency verification with checksums, so that a mirror of Maven Central needs no trust.
- The submission of the `foss` flavor to f-droid.org.
