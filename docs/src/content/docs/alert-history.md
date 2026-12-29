---
title: Alert history
---

The history shows which alerts fired, when they started and when they ended.
Alertmanager only knows the alerts that fire at the moment, so the history comes
from the DragonEye [relay](relay.md).

To open the history, tap the clock in the top bar of the alerts. If the
active profile has no relay URL, the page says _No relay_ and has a button to the
settings. _Show the history_ in an open alert
shows only this alert.

## Timeline

The newest alert is at the top. The alerts are sorted into days by the time of
their start, in the time zone of the phone. An alert that started on Monday and
ended on Tuesday is thus on Monday. Each entry has the start, the end and the
duration. If the end is on another day, it has its date.

The symbol on the left is the severity, which comes from the label `severity`. An
alert that still fires has a coloured background. Its duration ends at the time at
which the app loaded the list.

![The history with the period of 7 days, one label filter and the alerts of today and yesterday](images/alert-history/timeline.png)

The app loads 100 entries. When you scroll to the end of the list, it loads the
next ones. If this fails, the entries stay on the screen and _Try again_ is below
them.

To load the list again, pull it down. The app also loads it again when you come
back after more than five minutes.

## Period and labels

The buttons at the top set the period: the last day, 7 days or 30 days, or
the days that you choose with _Dates_. An alert is in the list if it fired at some
time in the period, so it may have started before it.

To see only some alerts, enter a label filter and tap the plus sign. The filters
have the notation of Alertmanager, and the quotes around the value are optional:

| Filter            | Finds the alerts                                    |
| ----------------- | --------------------------------------------------- |
| `severity=page`   | with this value                                     |
| `severity!=info`  | with another value, or without the label            |
| `instance=~web.*` | whose complete value matches the regular expression |
| `instance!~web.*` | whose complete value does not match it              |
| `team=`           | without the label                                   |

If there are several filters, an alert must match all of them. To remove a filter,
tap it.

## One alert

Tap an entry to see its labels, its annotations and the time of the last
notification. On a wide screen this opens next to the list. Tap a label to use it
as a filter.

_All times of this alert_ shows each time that the same alert fired. Two alerts are
the same if all their labels are equal. _Open alert_ is only there while the alert
fires, because Alertmanager does not know it any longer after its end.

![All times of the alert HighRequestLatency. The first entry still fires, and the end of the third one is not known](images/alert-history/one-alert.png)

## Alerts without an end

Alertmanager sends no notifications for a silenced alert, and an acknowledgement is
also a silence. If `DRAGONEYE_RELAY_ALERTMANAGER_URL` is set in the
[configuration of the relay](relay.md#configuration), the relay asks Alertmanager
every 15 seconds. The history then also has the silenced alerts, and the end of an
alert can be up to 15 seconds late.

A silenced alert that starts and ends between two of these requests is not in the
history, because the relay never sees it.

Without this setting, an alert that starts and ends during a silence is not in the
history. If an alert ends during a silence, the relay does not receive its end, and
the app asks Alertmanager if the alert still fires:

- If it does, the entry shows how long it fires.
- If it does not, the entry shows _End not known_.
- If Alertmanager does not answer, or if the profile has no data source for it, the
  entry shows _No end received_. The alert may still fire.

## Limits

The history starts when Alertmanager sends its first notification to the relay.
Older alerts are not there. The relay deletes an entry some time after its end, by
default after 30 days.

## Problems

If the app shows _Not permitted_, the relay refused its access token or the profile
has none. This token is not the login of Grafana. Enter your token of the relay
in the profile again. The operator can have removed your user or made a new token.

If the history misses alerts that Grafana shows, the operator of the relay may have
[limited your alerts](relay.md#filter).

If the app shows _Server not reachable_, check the relay URL in the profile. The
dashboards may still work, because they come from Grafana.
