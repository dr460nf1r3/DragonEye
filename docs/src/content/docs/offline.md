---
title: Without a connection
---

The app keeps the last data of a profile on the phone. If the server is not reachable,
the app shows this data and says how old it is. This also works if you start the app
without a connection.

## What the app keeps

| Data               | Kept when                                                                                        |
| ------------------ | ------------------------------------------------------------------------------------------------ |
| Alerts, silences   | Each time the app reads them, also in the [background](background-updates.md)                    |
| Dashboard list     | Each time the app loads the complete list                                                        |
| Starred dashboards | While they are open, at most once per minute, and with the [refresh](#refresh-in-the-background) |

If you open a starred dashboard, the app also queries the panels that are further down or in
a closed row, so that they have data later. It does this again after 15 minutes at the
earliest. If the query of a panel fails, the panel keeps its earlier result.

The app does not keep dashboards without a star, results of the query console, the alert
history, targets, rules or the stack health. Log lines and traces are never kept, because they can
contain passwords and personal data. The app only keeps the results of Prometheus data sources
and of metric queries of Loki. If a panel has a query for another data source, it shows
_Only metrics are saved_ without a connection. See [Logs panel](dashboards.md#logs-panel).
An alert list and a news panel show _Not in the saved data_. A dashboard list panel shows it in place
of the recently viewed dashboards.

The annotations and the alert states of a dashboard are part of its saved data, without the
authors of the annotations. They are from the last time that you opened the dashboard, or from the
last [refresh in the background](#refresh-in-the-background). If a filter was missing in an annotation query or the
answer was not complete, the menu of the dashboard has _Annotations_ with the reason.

## What the screens show

The top bar of each screen has the age of its data, for example _2 minutes ago_. Data
with the clock icon is old: the last attempt to read it failed, or it is older than 30
minutes. A message above the data has the reason, for example _No network_ or _Server not
reachable_, and the exact time.

![The alert list without a network, with a message above the alerts that says how old they are](images/offline/alerts.png)

- An alert shows when it started and not how long it fires, because it may have ended
  since. If the list was empty, the app says at what time there was no alert.
- A silence whose end has passed shows _if nobody changed it_, because somebody could
  have extended it in the meantime.
- A dashboard has the time range and the variables of the saved data. You cannot change
  them until the server answers again, and TalkBack reads this reason on each of these
  buttons. Zoom, legend and full screen work.
- A panel without data shows _Not in the saved data_. If a panel is more than 5 minutes
  older than the newest one, it shows its own age.

![A dashboard with its saved data and the age of the data above the panels](images/offline/dashboard.png)

You can also share saved data, for example a chart as an image. The image has the time at which the app read the data.
See [Share a panel](dashboards.md#share-a-panel).

In the dashboard list, a dashboard that is not on the phone has the text _Not saved_. Tap
it to open it anyway, for example if the connection is back.

![The dashboard list without a network. Two starred dashboards have the age of their data](images/offline/list.png)

If the network of the phone changes, the screen reads the data again after one second. You
can also pull it down or tap _Try again_.

If Grafana refuses the request (_Not permitted_) or no longer has the data (_Not found_),
the app deletes the kept data that belongs to it.

## Changes need a connection

You cannot acknowledge an alert, change a silence or set a star without a connection. The
buttons stay visible, but the app refuses the change with a message and does not send it
later. If you still want it when the connection is back, tap _Try again_ or repeat the
change.

_No answer_ is different: the connection ended after the app sent the change, so the
server may have it. Look at the list before you repeat it.

## Refresh in the background

By default the app reads a dashboard only while it is open. To keep the starred dashboards
of a profile up to date, open the profile in the settings, tap _Refresh starred dashboards_
and choose an interval from 15 minutes to 24 hours. The refresh is off by default, because
each run sends all queries of these dashboards to your server.

![The section Refresh in the background with an interval of one hour, both conditions and the result of the last refresh](images/offline/refresh.png)

- _Only on an unmetered network_ and _Only while charging_ are on by default. As long as one
  of them is not met, there is no refresh.
- The interval is a minimum. Android can start a refresh much later, for example if the
  phone is not in use.
- A refresh uses the default time range of the dashboard, and the variables that you chose
  last. It ends after 2 minutes, and the next one starts with the dashboard that has the
  oldest data.
- If the server does not answer or the login has ended, the refresh stops and the old data
  stays. The profile shows the time and the result of the last refresh.

Nothing is refreshed while you are signed out or if no dashboard has a star.

## Delete the data

_Data for offline use_ in the settings has the size of the data of all profiles. _Delete
saved data_ deletes it, and the app keeps new data from then on. If you turn the switch off,
the data is deleted and the app keeps none.

The app also deletes data in these cases:

- You sign out, delete the profile or change its Grafana URL. This deletes the data of the
  profile.
- The session ended by itself and another user signs in. Until then the data stays on the
  phone, but the app only shows it after the same user has signed in again.
- Grafana answers that you may not read the data or that it does not exist.
- You remove the star of a dashboard. If you remove it in Grafana, this happens the next time
  the app loads the list.
- The data is older than 30 days, or all data together needs more than 64 MiB. In the second
  case the oldest dashboards are deleted first.

A sign-out also works if the app cannot delete the data, for example because the storage of the
phone is full. The message _Some data is still on this phone_ is then above each screen. The app
does not show this data any more and tries to delete it again each minute and at each start. If
the message stays, free some space.

The data is encrypted with a key of the Android Keystore and is not part of a backup. If the
[app lock](profiles.md#app-lock) is on, the app shows nothing of it before you unlock. The
refresh in the background also works while the app is locked.
