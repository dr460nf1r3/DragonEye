---
title: Alert lists
---

An alert list panel shows the alerting rules of Prometheus with the number of their alerts. The app reads them from the
Prometheus data source of your profile.

![An alert list panel in full screen. Each row has a mark for its state, the name of the rule, the state with its start, the number of the alerts and the labels](images/alert-list/alert-list.png)

On the dashboard, the panel shows as many rows as it has space for, and the last line is the number of the others. Tap
the title to open the panel in full screen, which shows all rows.

A tap on a row that is firing opens the [alerts](alerts.md) with the same labels. A tap on a pending or inactive row
opens the rule in the list of [rules](targets-and-rules.md), because Alertmanager only knows alerts that fire.

The first line below the name is the state and the time at which the oldest alert of the rule started. If the panel has
a filter for labels, the row also says how many alerts of the rule the filter leaves out.

## Alerts that the app does not read

The app does not read the alerts that Grafana manages itself. What the panel shows depends on its options:

| Option of the panel                                 | Panel in the app                                                                     |
| --------------------------------------------------- | ------------------------------------------------------------------------------------ |
| No data source                                      | The rules of Prometheus. The full screen says that the alerts of Grafana are missing |
| The Prometheus data source of your profile          | The rules of Prometheus                                                              |
| Another data source                                 | A message with the name of the data source, and no list                              |
| Data source _Grafana_, or a folder                  | A message that Grafana manages these alerts, and no list                             |
| Only the states _Recovering_, _No data_ and _Error_ | A message that Prometheus does not have these states, and no list                    |

If a list is empty, it says _No alerts in Prometheus_. This does not mean that Grafana has none.

## Options

The panel uses the view as a list or as a number, the number of rows, the order, the name, the filter for labels, the
states, the groups, _Alerts linked to this dashboard_ and _Show alerts with 0 instances_. The name and the filter can
contain variables. If the filter has a syntax error, the panel shows all alerts, as in Grafana.

If _Show instances_ is on, each rule is followed by its alerts. A list with groups has no rules, and each label that the
panel groups by must be on the rule. The alerts of the other rules are at the end, below _Without a group_.

These options have no effect in the app: the colours, the thresholds and the value mappings of the number. The number
of rows has no effect on groups, as in Grafana.
