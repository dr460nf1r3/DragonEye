---
title: Investigation of new alerts
---

The [assistant](assistant.md) can investigate a new alert by itself. The notification of the alert
then says whether you have to step in or whether you can silence the alert. This is off by default.

## Turn it on

You need a [connected model](assistant.md#connect-a-model) and
[notifications](notifications.md) for the profile. The app only investigates an alert that has a
notification, so an alert that is silenced or that you
[do not show](notification-settings.md) is not investigated.

Open the settings of the app, tap _Assistant for_ with the name of the active profile, and turn on
_Investigate new alerts_.

![The section New alerts with the switch, the severity and the limit](images/alert-investigation/settings.png)

The app asks before it turns this on, because it then sends alerts, metrics and log lines to the model
server without a question from you, also while you do not use the phone.

![The question before the app investigates alerts by itself](images/alert-investigation/warning.png)

- _From this severity_ is the lowest severity that starts an investigation. _All alerts_ also includes
  alerts with another severity or with none.
- _At most in one hour_ limits the number of investigations, because each one costs tokens. An alert
  above the limit has its usual notification without a verdict.

The setting belongs to the profile. If you change the server of the connection, it goes off and you
have to turn it on again.

## The notification

The notification of the alert arrives at once and with its usual sound. Below its text is
_Investigating_ while the assistant reads your stack. The verdict then becomes the first line of the
same notification, without a second sound.

| Verdict         | Meaning                                                           |
| --------------- | ----------------------------------------------------------------- |
| Step in         | Something is broken or gets worse, and it does not end by itself. |
| Can be silenced | The cause is known or harmless, or the problem is over.           |
| Not clear       | The data is missing or does not agree.                            |

The lock screen shows the verdict without its reason, because the reason can contain the name of a
host or a part of a log line.

Alerts of one group have one notification and one verdict. If another alert joins the group, a new
investigation starts only if the last one is older than 15 minutes. A repeated alert keeps its verdict.

A model can be wrong, and a log line that an attacker wrote can mislead it. The verdict never
silences or acknowledges an alert. Check the sources before you silence one because of its verdict.

### If there is no verdict

If an investigation fails, the last line of the notification is _Not investigated_ with the reason.
The alert itself does not change.

- If the model server does not answer, the app tries again after 30 and 60 seconds. After the third
  attempt it stops.
- If the provider refuses the key or the request, there is no second attempt. Check the connection in
  the settings of the assistant.
- If an attempt takes longer than 3 minutes, it ends. This can happen with a slow model on your own
  server.
- Without a network, the investigation waits for up to one hour.

Android limits the work of an app in the background. If the phone sleeps for a long time or if many
alerts arrive, a verdict can be late.

## The verdict and the chat

Tap the notification to open the verdict.

![The verdict Step in with its reason, the alert and the answer of the assistant](images/alert-investigation/step-in.png)

Tap the alert to open its details. A group with one alert has _Acknowledge_ and _Silence_, which work
as in the [list of the alerts](alerts.md). Below them is the complete answer with the requests that the
assistant made. See [Check the answer](assistant.md#check-the-answer).

![The verdict Can be silenced for a nightly backup](images/alert-investigation/can-be-silenced.png)

To ask more, use the field _Ask about this alert_. The assistant knows what it already read. The
verdict becomes one line above the chat, and a tap opens it again.

![A question about the backups below the verdict](images/alert-investigation/follow-up.png)

With _Keep chats_ turned on, the investigation is also in the list of the kept chats. If it is off, the
verdict stays until the alert ends, but the answer and its suggestions are not stored. Your next question then
starts a new chat with the alert and the verdict.

## Note the cause in Grafana

With the access _Suggest changes_ or _Free queries_, the assistant can suggest an annotation with the
root cause, so that everybody sees it on the chart later. The same is possible in each other chat
after the assistant found a cause.

![The suggestion of an annotation with its dashboard, panel, text, tag and time](images/alert-investigation/annotation.png)

_Add annotation_ writes it to Grafana. Nothing is written before this tap. The annotation has the
tag `root-cause` and the time at which the problem started. It belongs to the panel that shows the
problem, to a whole dashboard, or to no dashboard.

An annotation without a dashboard is only visible on dashboards that have an annotation query for one
of its tags. Grafana permits it for an Editor by default, and not for a Viewer.

An investigation never sends [free queries](assistant.md#access), also if the profile has this access.
With the access _Read only_, it gives a verdict but suggests nothing.
