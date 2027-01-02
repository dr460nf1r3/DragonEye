---
title: Notifications
---

The app shows one notification for each alert group of Alertmanager, that is for
the labels in `group_by`. If two profiles have the same group, each profile has its
own notification, with the name of the profile at the top.

The title has the severity and the name of the first alert, which is the worst one.
Below it is the annotation `summary` of this alert. Open the notification to see a
line for each more alert, up to six. The last line counts the alerts that have no
place.

An alert that ends or is silenced leaves the notification. When the last one is
gone, the notification goes too. If you swipe a notification away, it comes back
when the group has a new alert or when Alertmanager repeats it.

A touch on the notification opens the alerts of the group in the app. If the app lock is
on, you must unlock the app first.

Android shows several notifications of a profile as one group, and each profile has its
own group with its name. A touch on the closed group opens all alerts of this profile. If
another profile is selected in the app, the app changes to the profile of the notification
or of the group.

## Sound

Android has a notification channel for each severity, in a group with the name of
the profile. To change the sound or to turn a severity off, open the notification
settings of the app in Android and tap the channel. Which alerts make a sound, and the
quiet hours, are in the [notification settings](notification-settings.md) of the app.

![The settings of the app, with Alerts on this phone between the profiles and the app lock](images/notifications/settings.png)

| Channel                    | Alerts                                                  | Shown at the top of the screen |
| -------------------------- | ------------------------------------------------------- | ------------------------------ |
| Critical alerts            | Severity `critical`, `page` or `error`                  | Yes                            |
| Warnings                   | Severity `warning`                                      | No                             |
| Information                | Severity `info`                                         | No                             |
| Other alerts               | No severity or another value                            | No                             |
| Alerts that cannot be read | The app knows that there is an alert, but not which one | Yes                            |
| Silences that end soon     | None, see [below](#silence-that-ends-soon)              | No                             |
| Groups of notifications    | None, only the closed group of a profile                | No                             |

A silent notification uses the same channel as one with a sound. If you turn a
channel off, Android hides all of its notifications.

Do not turn the channel _Groups of notifications_ off. Without it, Android can put the
notifications of all profiles into one group, and a touch on this group opens the app in
the profile that you used last.

## Actions

- _Acknowledge_ silences the alerts of the notification for 30 minutes, or for the
  time in the [profile](profiles.md#rules-for-silences), with a
  comment that starts with `ACK!`. See
  [Acknowledge an alert](alerts.md#acknowledge-an-alert).
- _Silence 1 h_ does the same for one hour, with the comment
  _Silenced with DragonEye_.
- _Open_ opens the alerts of the group.

The app reads the alerts again before it creates the silence, and uses only the
alerts of the notification that still fire. The silence has the labels that these
alerts have in common, see [Shared labels](alerts.md#shared-labels). If only one of them
fires, [another alert with the same labels and more](alerts.md#alerts-with-more-labels) stays
active. If no alert
fires any more, the app creates nothing and removes the notification.

After an action the notification says _Acknowledged_ or _Silenced_ for 10 seconds.
Tap _Undo_ in this time to end the silence. The alerts then count as new, so the
notification can make a sound again. To end the silence later, use the list of
[silences](silences.md).

## Verdict of the assistant

The assistant can investigate a new alert and add its verdict to the notification. See
[Investigation of new alerts](alert-investigation.md).

## Silence that ends soon

15 minutes before the end of a [silence](silences.md) that you created, the app shows
the notification _Silence ends soon_, or _Acknowledgement ends soon_ if its comment
starts with `ACK!`. It has the matchers and the comment of the silence, and counts down
to the end. The time, and the silences of other people, are in the
[notification settings](notification-settings.md#silences).

- _+1 hour_ and _+4 hours_ add the time to the end that the silence has in
  Alertmanager, also if somebody changed it in the meantime. The notification then says
  _Silenced until_ with the new end.
- _End now_ ends the silence. If one of its alerts still fires, Alertmanager sends
  notifications for it again.

You can tap _Undo_ for 10 seconds after each of them. The undo of _End now_ creates a
copy of the silence, because Alertmanager cannot start an ended silence again. A touch on
the notification opens the list of silences.

For a silence that you created, the notification is a Live Update. Android can then show
the countdown in the status bar and at the top of the lock screen. If you turn the Live
Updates of the app off in the system settings, you get a usual notification with the same
content and actions.

The notification goes when the silence ends, or when it is extended or ended in another
tool and the app reads the silences again. If you swipe it away, it does not come back for
this silence, unless the silence is extended and ends soon again.

There is no notification in the following cases:

- The silence is not longer than the time of the setting, for example a silence of 10
  minutes with the default of 15 minutes.
- Another tool created or changed the silence, and the app did not read the alerts since
  then. See [Background updates](background-updates.md#silences).
- The creator in the form of the silence is not your name in Grafana, and the setting for
  the silences of other people is off.

## Lock screen

If Android hides sensitive content on the lock screen, the notification only has the
number of alerts for each severity, for example _2 critical alerts, 1 warning_. The
notification of a silence only has its title and the countdown. If you permit sensitive
content in the settings of Android, the lock screen shows the names and the summaries of
the alerts, and the matchers and the comment of the silence too.

By default, Android asks you to unlock the phone before an action
that changes something runs. The app checks this again when the action runs.
If the rule is stricter than at the time of the notification, the app changes
nothing and the notification says _Unlock the phone and try again_.

## If an action fails

After most errors the notification keeps its actions, so you can try again. The app
does not repeat an action by itself.

- _Not acknowledged: Not permitted_: your account has the role Viewer in Grafana.
  Creating a silence needs the role Editor or Admin. _Not extended_ and _Not ended_ have the
  same reasons.
- _Not acknowledged: Server not reachable_: there was no connection.
- _No answer, so the result is not known. Open the app to check the silences._:
  there was no answer within 8 seconds, or the connection ended after the app sent the
  change, so the change may exist or not. The app reads the alerts or the silences again
  when it can, and then corrects the notification. If the notification stays, tap _Open_
  and look at the alerts or at the list of [silences](silences.md).
- _Not acknowledged: Signed out_: the session has ended. Open the app and sign in.
- _Nothing is changed. Open the app to confirm it._: the silence would match more
  than 10 alerts, or than the number in the [profile](profiles.md#rules-for-silences), or
  the alerts have no label in common, or another alert has the same labels. Tap _Open_ and choose the alerts in the app. For an extension, open the list of [silences](silences.md) and
  extend the silence there.
- _Silence ended_ after _+1 hour_: the silence was over before your touch, so the
  app changed nothing. Create a new silence if you still need it.

_New alert that the app cannot read_ means that there is a new alert, but Alertmanager
did not give it to the app. The line below has the reason. Tap the notification to
open the profile. The app remembers the alert. When it can read the alerts again, it
removes this notification and shows the alert if it still fires. See
[After a push message](background-updates.md#after-a-push-message).

If there is no notification at all, open _Alerts on this phone_ in the settings of the
app. It shows whether Android permits the notifications, and what is wrong with the push
service.
