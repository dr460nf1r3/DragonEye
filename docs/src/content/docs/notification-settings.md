---
title: Notification settings
---

To open this screen, tap _Alerts on this phone_ in the settings of the app.

The settings have two parts. The push service, the polling, the receivers and the alert
filter belong to the active profile. The rules for the severities, the quiet hours, the silences,
the lock screen and the watch apply to all profiles. On a wide screen the two parts are next to each other.

Each change is saved at once. If the phone cannot save it, for example because its
storage is full, a message at the bottom of the screen starts with _Not saved_, and the
setting keeps its old value. Free some storage and change the setting again.

## Permission

Android shows no notification of an app without your permission. If it is missing,
_Notifications are blocked_ is at the top of the screen. Tap _Allow notifications_
to get the question of Android.

After the second refusal, Android does not ask again. The button is then _Open
system settings_, where you can allow the notifications of the app. If you refused
twice at an earlier time, the first tap on _Allow notifications_ only changes the
button.

![The notification settings without the permission, with the button Allow notifications above the state of the profile](images/notification-settings/permission.png)

## State of the profile

The first card shows how the alerts of the active profile reach the phone:

| Title                      | Meaning                                                                      |
| -------------------------- | ---------------------------------------------------------------------------- |
| _Registered for push_      | The relay knows this phone. The card has the push service and the last time. |
| _Not registered yet_       | The push service or the relay did not answer yet.                            |
| _Checked every 15 minutes_ | The profile has no relay URL, so the app asks Alertmanager at intervals.     |
| _Notifications are off_    | You turned them off for this profile.                                        |
| _No Alertmanager_          | The profile has no data source for the alerts. Choose one in the profile.    |

Another title is a problem, see [Problems](#problems).

## Push service

A profile with a relay URL gets its alerts through a push service:

- _Automatic_ uses Firebase Cloud Messaging if the relay and the phone have it, and
  otherwise UnifiedPush.
- _Firebase Cloud Messaging_ sends the messages through Google. A message has the
  fingerprints of the alerts, which are hashes of their labels. Google can also see
  the time of each message. This entry is missing in a version of the app without
  the Google libraries.
- _UnifiedPush_ needs a distributor, which is an app that receives the messages, for
  example ntfy.
- _Off_ stops the notifications of this profile.

With _Automatic_ and _UnifiedPush_, the distributors on the phone are below the push
service. Choose one of them, also if there is only one, because the app does not register
at a distributor that you did not choose. All profiles use the same distributor.

## Check for alerts

A profile without a relay URL has no push service. The app asks Alertmanager every
15, 30 or 60 minutes instead, or never with _Off_. A shorter period is not possible,
because Android does not permit it for work in the background. Android can also delay
a check to save energy, so an alert may be later than the period.

## Receivers

Alertmanager sends each alert to one or more receivers. By default you get the alerts
of all receivers, also of those that are added to its configuration later. To get
only some of them, select their names. If you clear the last one, _All receivers_ is
selected again.

A receiver that you selected and that is no longer in the configuration has the text
_Not in Alertmanager any longer_. No alert can come from it, so clear it if you do
not need it.

## Alert filter

By default you get _All alerts_. To get fewer notifications, tap the filter and add a
matcher for a label, for example `team` _is_ `db`. The operators are the ones of a
[silence](silences.md). If you add more than one matcher, an alert must match all of
them. The filter is saved when you tap _Save_. If you close the sheet with the X, with a swipe
down or with the gesture for back, your changes are discarded.

![The sheet with the alert filter, which has one matcher for the label team](images/notification-settings/matchers.png)

With a relay, the relay already leaves out the other alerts, so they do not wake the
phone. The app also applies the filter itself, for example if the relay did not get the
last change yet or if the profile has no relay. The filter does not change the lists of
the alerts and the history in the app.

If the operator of the relay set limits for you, they are below the filter. Your filter
can only remove more alerts, and only the operator can change the limits. If the text says
that the operator sends you no alerts at the moment, ask the operator, because one of
your groups is possibly missing in the configuration.

## Severities

The severity comes from the label `severity` of an alert. _Other_ is for an alert
without this label or with an unknown value. Tap a severity to set what happens in
the quiet hours and outside of them:

- _Sound_ shows the alert with a sound.
- _Silent_ shows it without a sound.
- _Not shown_ shows nothing. If you use it only in the quiet hours, an alert that still
  fires appears later. With a relay this happens at the first push message after the
  quiet hours, and without a relay at the first check. The end of the quiet hours alone
  does not show it.

![The sheet for the severity Warning, with a choice outside the quiet hours and one in the quiet hours](images/notification-settings/rule.png)

These are the default rules:

| Severity | Outside the quiet hours | In the quiet hours |
| -------- | ----------------------- | ------------------ |
| Critical | Sound                   | Sound              |
| Warning  | Sound                   | Silent             |
| Info     | Silent                  | Silent             |
| Other    | Sound                   | Silent             |

A critical alert makes a sound in the quiet hours by default. Change its rule if you
do not want this.

## Quiet hours

_Use quiet hours_ starts with 22:00 to 07:00 on each day. Tap the start or the end to
change it. If the end is not later than the start, the quiet hours end on the next
day. The same time for both is 24 hours.

The selected days are the days on which the quiet hours start. With Friday, 22:00 and
07:00, they thus end on Saturday morning. Without a selected day they never start.
The times are in the time zone where the phone is.

If you turn the quiet hours off, the app forgets their times and days.

## Silences

With _Tell me before the end_, the app shows a notification before a silence ends, in
which you can extend the silence or end it. See
[Silence that ends soon](notifications.md#silence-that-ends-soon). It is on by default.

_Time before the end_ is 5, 15 or 30 minutes, or 1 hour. A silence that is not longer than
this time gives no notification. With 1 hour, this also applies to an acknowledgement,
which is 30 minutes long by default.

By default you only get the notification for the silences whose creator is your name in
Grafana. With _Silences of other people_ you get it for each silence in Alertmanager, also
for those that a tool created.

The notification makes a sound, but not in the quiet hours. To change the sound, use the
channel _Silences that end soon_ in the notification settings of Android.

![The settings for the silences, with 15 minutes before the end and the silences of other people](images/notification-settings/silences.png)

## Lock screen

By default you must unlock the phone to acknowledge or silence an alert, or to extend or
end a silence, from its notification. With _Actions without unlock_, each person who holds the phone can do
it on the lock screen.

This is not possible while the app lock is on. The app keeps your choice, and it
applies again when you turn the app lock off.

## Watch

This section is only there if the app is on a watch that is paired with the phone. With
_Actions from the watch_, you can acknowledge and silence alerts on the watch, also while the
phone is locked. It is on by default. The watch must have a screen lock and be unlocked, or
the phone refuses the action.

![The setting Actions from the watch, which is on](images/notification-settings/watch.png)

If you turn it off, the watch still shows the alerts. While the app lock is on, no action from the
watch is possible, and the watch only gets the number of alerts. The app keeps your choice,
and it applies again when you turn the app lock off.

See [Watch](watch.md) for the app on the watch. A version of the app without the Google
libraries has no connection to a watch.

## Problems

_Try again_ starts a new registration for all profiles.

![The notification settings after the relay refused the phone, with the buttons Try again and Open profile](images/notification-settings/problem.png)

| Title                     | What to do                                                                                                                                                                                                                 |
| ------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| _Choose a distributor_    | Choose one below the push service, also if there is only one.                                                                                                                                                              |
| _No push service_         | Install a distributor or choose another push service. The card says which of them applies.                                                                                                                                 |
| _Relay not reachable_     | Check the network, the VPN and the relay URL in the profile.                                                                                                                                                               |
| _Relay refused the phone_ | Enter your token of the relay in the profile again. The operator can have removed your user or made a new token. If the token is correct, the operator has to update the [relay](relay.md), as an old one may not do push. |
| _Too many devices_        | The card says how many devices you can have. Delete the profile on a phone that you do not use any longer, or ask the operator for a higher limit.                                                                         |
| _Relay not ready_         | The relay has too many requests or an error. The app keeps the token and tries it again once a day. Tap _Try again_ to do it earlier.                                                                                      |
| _Registration failed_     | The push service could not register the app. Try again.                                                                                                                                                                    |
| _Distributor needs you_   | Open the distributor and complete what it asks for, for example a login. Then try again.                                                                                                                                   |
| _Registration ended_      | The distributor removed the app. Try again to register it.                                                                                                                                                                 |

A profile with a relay URL does not ask Alertmanager at intervals when the push does
not work. Until the problem is solved, there are no new notifications.

If the receivers do not load, the card in their place has the error of Grafana. The
receivers that you selected before still apply.
