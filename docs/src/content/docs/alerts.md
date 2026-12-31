---
title: Alerts
---

The app shows the alerts that fire in the Alertmanager of the active profile or of
all profiles, and silences them. To open them, tap _Alerts_ in the navigation. The profile needs a data source for Alertmanager, see
[Profiles and login](profiles.md). If it has none, the app says _No Alertmanager_
instead of the list.

An alert that is resolved is not in the list, because Alertmanager only knows the
alerts that fire.

## Alert list

The tiles at the top count the active alerts of each severity. The severity comes
from the label `severity`: `critical`, `page` and `error` are critical, `warning`
and `info` have their own tile, and all other values are in _Other_.

![The alert list with a tile for each severity and the alerts in groups by their name](images/alerts/list.png)

The top bar also has a button for the [silences](silences.md) and one for the
[history](alert-history.md) of all alerts, which needs a relay. The menu at the
end of the top bar opens the [stack health](stack-health.md), which has the state of
Alertmanager, and the settings. If you have two or more profiles, the silences and the
history are in this menu.

The list loads again every 30 seconds while it is on the screen. To load it at
once, pull it down. The phone vibrates shortly when the pull starts the refresh, and
when an alert on the screen starts, ends or is silenced. If a refresh fails, the old alerts stay and a message above
them says how old they are. See [Without a connection](offline.md).

### Alerts of all profiles

If you have two or more [profiles](profiles.md), the top bar has a button with the name of the active profile. Tap it and
choose _All profiles_ to see the alerts of all profiles in one list. The app remembers this choice.

![The menu of the button with All profiles, Homelab, Work and Club. Club is signed out](images/alerts/choose-profiles.png)

![The alerts of three profiles in one list. Homelab and Work have two alerts each, and Club is signed out](images/alerts/all-profiles.png)

The alerts are below the name of their profile. The tiles count the alerts of all profiles, and the filters apply to all
of them. If a profile is signed out, tap its name to sign in. If the server of a profile does not answer, the message is
below its name, and you can still use the alerts of the other profiles.

_Acknowledge_ and _Silence_ use the server, the login and the [rules for silences](profiles.md#rules-for-silences) of the
profile that has the alert. If you open an alert of another profile, this profile becomes the active one, so the
dashboards and the logs also show its data. The back gesture leads to the same place in the list.

The silences, the history and the stack health in the menu are the ones of the active profile. To see the alerts of one
profile again, choose it in the menu of the button.

### Select several alerts

To silence or acknowledge several alerts at once, touch and hold one of them. Then tap each other alert that you want to
add, or tap the heading of a group to add all of its alerts. A second tap removes the alert or the group again. _Select
all_ in the top bar adds all alerts that the list shows.

![Two selected alerts in the list, with their number in the top bar and the buttons Acknowledge and Silence at the bottom](images/alerts/selection.png)

Tap _Acknowledge_ or _Silence_ at the bottom. Each selected alert gets a silence of its own with all of its labels, so the
alerts do not need a label in common, and the other alerts that fire at this time stay active. See
[Alerts with more labels](#alerts-with-more-labels). _Acknowledge_ leaves out the alerts that are silenced already.

The message has one _Undo_ for the whole action. If the action fails for some of the alerts, the message says for how many,
and these alerts stay selected, so you can try again. An alert that ends or that a filter hides leaves the selection.

To end the selection, tap the X in the top bar or use the back gesture. With TalkBack, double-tap and hold an alert. With a
keyboard, hold Enter.

### Grouping and filters

By default the alerts are grouped by `alertname`. To group them by other labels,
tap the filter icon in the top bar and choose one or more labels below
_Group by_. If you choose none, all alerts are in one group.

- To see only one severity, tap its tile. You can choose more than one.
- To see only active, silenced or inhibited alerts, tap the button below the
  tiles. An alert that is muted by a time interval of Alertmanager counts as
  inhibited.
- To filter by receiver or label, tap the filter icon. A label filter has the
  notation of Alertmanager: a name, one of the operators `=`, `!=`, `=~` and `!~`,
  and a value, for example `instance=~"web-.*"`. A regular expression must match
  the complete value.

The receivers and the label filters are also shown above the list. Tap one to
remove it.

The filters do not change the numbers on the tiles.

If you open the alerts of a rule from [Targets and rules](targets-and-rules.md), the
list starts with label filters for this rule. The list that you open from the
navigation keeps its own filters.

## Acknowledge an alert

To acknowledge an alert tells the other operators that you are looking at it, and
stops its notifications for 30 minutes. The [profile](profiles.md#rules-for-silences)
can have another time. There are four ways:

- In the list, swipe the alert to the right.
- In the heading of a group, tap the check mark. This acknowledges all alerts
  below the heading that are not silenced yet. Alerts that a filter hides are not
  part of the choice, but see the note on shared labels below.
- Open the alert and tap _Acknowledge_.
- [Select several alerts](#select-several-alerts) and tap _Acknowledge_.

With TalkBack, _Acknowledge_ and _Silence_ are in the actions menu of the alert.

A message says how many alerts are acknowledged and until when. To take the action
back, tap _Undo_ in this message. After a new action the message only undoes the
new one. To end an earlier acknowledgement, open the alert and tap _End now_.

![The alert list with the message that one alert is acknowledged until 12:30 PM, and the button Undo](images/alerts/acknowledged.png)

Alertmanager has no function to acknowledge an alert. The app creates a silence
that has your name in Grafana as the creator and a comment that starts with
`ACK!`. karma uses the same mark, so both show the acknowledgements of each other.

If the alert still fires after this time, it is active again and Alertmanager
sends its notifications. If you run
[kthxbye](https://github.com/prymitive/kthxbye), it extends each silence with
`ACK!` while its alerts fire, so the acknowledgement stays until the alert ends.

## Silence an alert

A silence is for an alert that you expect or that can wait. Swipe the alert to the
left, tap the crossed-out bell in the heading of a group, or open the alert and tap
_Silence_. Then choose the end:

- 1 hour, 4 hours or 1 day.
- _Until a time_, which is the next time that the clock shows this time, today or
  tomorrow.

The comment is optional. Without one, the silence has the comment
_Silenced with DragonEye_. To change the labels or to set an end that is further
away, tap _Edit all fields_. This is only possible for a single alert.

![The sheet for a silence, with the end, the comment and the labels that the silence matches](images/alerts/silence.png)

In an open alert, the arrow next to _Silence_ has the three durations. A tap on one
of them creates the silence at once.

### Shared labels

A silence for one alert matches all of its labels, also in a selection. A silence for a group matches
the labels that all chosen alerts have in common, so it can also match an alert that
is not in the group, or one that fires later. The sheet for a silence shows these
labels and the number of alerts that match.

If the alerts have no label in common, the app creates nothing, because the silence
would match every alert. [Select the alerts](#select-several-alerts), or group them by another
label.

### Alerts with more labels

An alert can have all labels of another alert and one more, for example `zone`. If you silence or acknowledge
the alert without `zone`, the silence gets the matcher `zone=""`, so the other alert stays active. Alertmanager
treats a missing label as an empty one. The sheet for a silence shows the labels that are left out this way,
and _Edit all fields_ shows the matcher. Delete it there if the silence should match both alerts.

The app compares the alert with the alerts that fire when you tap the action. An alert that starts later with the
same labels and more is silenced too, unless it has a label with such a matcher. A silence for a group has no such
matcher.

### Confirmation

If a silence or an acknowledgement matches more than 10 alerts, the app asks before it
creates it. For a selection it asks one time, with the number of alerts of all profiles. The number is in the [profile](profiles.md#rules-for-silences). If the [app lock](profiles.md#app-lock) is on, you must also unlock with
your fingerprint, your face or the screen lock of the phone. If you close the prompt or
the unlock fails, nothing is saved, and the app asks again and says why.

## Open alert

Tap an alert to see its labels, its annotations, its receivers and the time since
when it fires. On a wide screen it opens next to the list. An annotation with a web
address, for example `runbook_url`, is a link. The app
[shows the complete address](dashboards.md#addresses-from-the-server) before it opens in the browser.

_Show the rule_ opens the expression of the rule in the
[query console](query-console.md). Prometheus sends the expression with the alert. If
another program made the alert, the expression is missing, and the app opens the rules
and searches for the name of the alert instead.

_Show logs_ opens the [log screen](logs.md#from-an-alert-or-a-panel) with the labels
of the alert, from one hour before the alert started to 15 minutes after that. The
[profile](profiles.md) needs a Loki data source for this.

_Open in Prometheus_ opens the page
of the rule in the browser. The address comes from Prometheus, so it only works if
the phone can reach it.

For a silenced alert, the page also has its silences with the creator, the comment
and the end. _Extend by 1 hour_ adds one hour to the current end. _End now_ expires
the silence. Both have an undo. The undo of _End now_ creates a new silence with the
same end.

![An open alert that is acknowledged, with its silence, its labels and its receiver](images/alerts/alert.png)

If the profile has a relay, the page shows up to five earlier occurrences from the
last 30 days. _Show the history_ opens all of them. Without a relay it opens a page
that says what is missing. _End not recorded_ means that the relay got no message about the end,
for example because the alert was silenced at that time.

### Share an alert

_Share_ in the menu of an open alert sends it as text, for example to a chat. The text has the name, the state, the start,
the labels and the annotations. An annotation that is a link, for example `runbook_url`, is not in the text, because the
page does not show its address. If the data is old, the text says from when it is.

## If an action fails

- _Not permitted_: your account has the role Viewer in Grafana. Creating a silence
  needs the role Editor or Admin. The buttons stay visible, because the app does
  not know the permissions before Grafana refuses.
- _No network_ or _Server not reachable_: nothing is saved. The app does not keep the action for
  later, so tap _Try again_ when the connection works.
- _No answer. The change may be saved or not_: the connection ended after the app sent
  the change. The app does not send it again and reads the alerts and silences again.
  If they do not have the change, repeat the action.
- _Signed out_: the session has ended. Tap _Sign in_ and then repeat the action.
