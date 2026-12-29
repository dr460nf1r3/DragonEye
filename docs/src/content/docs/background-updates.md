---
title: Background updates
---

The app reads the alerts of a profile also when it is not open, and updates the
notifications. How it learns of a new alert depends on the profile:

- With a [relay](relay.md), the relay sends a push message to the phone. The app then
  reads the alerts at once.
- Without a relay, the app asks Alertmanager at a fixed period. This is called
  polling.

In both cases the app reads the alerts from Alertmanager through Grafana, with the
login of the profile. The phone must reach Grafana at that moment. If you turn the
notifications of a profile off, the app does neither for this profile.

## Polling

The period is 15, 30 or 60 minutes for each profile. The default is 15 minutes, and
Android does not permit a shorter period for this kind of work. The profile needs a
data source for Alertmanager, see [Profiles and login](profiles.md).

An alert that starts and ends between two polls gives no notification. If you need an
alert within seconds, use a relay.

A longer period needs less energy. If a poll fails, for example because the phone
cannot reach Grafana, the app tries again at the next period.

A profile with a relay URL never polls, also if the push does not work.

## After a push message

If the phone has no network when the app wants to read the alerts, the app waits until
there is one. If Grafana or Alertmanager does not answer, the app tries again after
30 seconds, and then after 1, 2 and 4 minutes. After the fifth attempt it gives up,
and the notification _New alert that the app cannot read_ stays.

The app remembers the alerts of a push message that it could not show. They appear at
the next push message of the profile, also if that one is about another alert, or after
an action in a notification. An alert that ended in the meantime does not appear. If
there is no other push message, Alertmanager repeats the notification of an alert that
still fires after its `repeat_interval`, and the relay then sends a new one.

If several push messages arrive for one profile, the app handles them in their order.

Once a day the app also registers the phone with the relay again, because the address
at which a push service reaches the phone can change.

## Data without a connection

Each time the app reads the alerts or the silences in the background, it also keeps them for
the time [without a connection](offline.md). The app can also refresh the starred dashboards,
but only if you turn this on in the profile.

## Silences

The app reads the silences of a profile after it read the alerts, and also after you
create, change or end a silence in the app. It then knows when the next silence ends, and
reads the silences again shortly before, at the time of the
[setting](notification-settings.md#silences). This also works for a profile with a relay
when no push message arrives, and after a restart of the phone.

The app learns of a silence from another tool, such as karma, only when it reads the alerts
the next time. With a relay this is at the next push message, so a silence that starts and
ends without one gives no notification.

If the phone has no network at this time, the app waits until there is one. If the silence is
over by then, there is no notification.

## Updates that come late

Android decides when an app can work in the background, so the period is not exact. If
the phone lies unused with the screen off, Android collects the work of all apps and
does it at longer intervals. A poll can then come much later than its period, and the
notification of a silence that ends soon can come late or not at all. Android
also gives less time to an app that you rarely open.

If the updates come late or not at all, check the following:

- In the system settings of the app, the use of the battery must not be _Restricted_.
- If you ended the app with _Force stop_ in the system settings, Android does no work
  for it until you open it again.
- The login of the profile must be valid. Open the app and select the profile. If it
  asks you to sign in, the app could not read the alerts in the background either.
