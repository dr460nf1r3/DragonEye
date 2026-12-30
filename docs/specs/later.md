# The remaining items

Follow-up 9. Each item gets its own file before its work starts. Only the Wear Widget has one already.

- Grafana-managed alerts: the rules of Grafana, their state history and the internal Alertmanager. The test
  stack has no such rules, so it needs them first.
- Links to Grafana Explore.
- On-call: critical alerts that pass Do Not Disturb with the system permission for this, and an escalation when nobody
  acknowledges an alert.
- Wear OS 7: the [Wear Widget](wear-widget.md), when its libraries are stable.
- OIDC at the relay, when a released Authelia version has the fix that [relay-users.md](relay-users.md) names.
- Gradle dependency verification with checksums, so that a mirror of Maven Central needs no trust.
- The submission of the `foss` flavor to f-droid.org.
