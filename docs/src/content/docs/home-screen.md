---
title: Widgets, tile and shortcuts
---

The home screen and the Quick Settings can show how many alerts fire, without opening
the app. All of them need a profile that is signed in. See
[Profiles and login](profiles.md).

## Widgets

There are three widgets. _Firing alerts_ shows the number of firing alerts of one
profile, by severity. _Stat panel_ shows the values of one panel of the type Stat.
_Chart panel_ shows the chart and the last values of one panel of the type Time series.

To add a widget, touch and hold the home screen, open the widgets and choose DragonEye, or
DragonEye FOSS if you have this flavor. The app then asks for the profile. It leaves out
this step if only one profile fits. _Firing alerts_ only lists profiles with an
Alertmanager data source.

For _Stat panel_ and _Chart panel_, you also choose a dashboard and one of its panels of
this type. The starred dashboards are at the top.

![The list of dashboards in the setup of a widget. Two starred dashboards are at the top](images/home-screen/setup.png)

The widget stores its values on the phone without encryption, so it cannot show a panel
whose query can return log lines or parts of them, or whose data source is not Prometheus
or Loki. You cannot choose such a panel, and the list says why. See [Logs
panel](dashboards.md#logs-panel) for the queries that this applies to.

A panel with a transformation that the app does not have is also in the list with the
reason. Its values without the transformation would be wrong, and a widget has no space
for a notice. See [Data of a panel](panel-data.md) for the transformations.

![The list of stat panels in the setup of a widget. The panels Last error and Load per rack are grey, with the reason below their titles](images/home-screen/setup-log-lines.png)

If the panel depends on [variables](variables.md), the last step shows them. It starts
with the values that you chose in the dashboard. The widget has its own values after
that, so a change in the dashboard does not change the widget. A repeated panel always
keeps the value of the copy that you chose.

![The last step of the setup, with the values of the variables, the notice that they are not encrypted and the button Save](images/home-screen/setup-values.png)

These values are also stored without encryption. Do not choose a value that nobody else
may see, for example the name of a customer.

If you leave the setup without a choice, Android does not add the widget. To choose
something else later, touch and hold the widget and tap the button for its settings.

![The widget Firing alerts with 20 alerts, 2 of them critical, 5 warning, 12 info and 1 other](images/home-screen/alerts.png)

Silenced and inhibited alerts are not in the number, as in the alert list. The widget
has the colour of the worst severity, and it is green if no alert fires. A small
widget does not have space for each severity, so it shows the worst ones and how many
alerts are left. The smallest widget only has the number and the symbol of the worst
severity. Make it larger to see all of them.

![The widget Stat panel with the memory of four nodes, each with a symbol for its threshold](images/home-screen/stat.png)

_Stat panel_ and _Chart panel_ use the time range that is saved in the dashboard. The
variables that you did not change in the setup have the values that are saved in the
dashboard. _Stat panel_ shows up to 4 values and no graph. A small widget only has space
for the first values. `+3` behind a value means that the panel has three more values, so
make the widget larger to see them.

![The widget Chart panel with the last values of three lines, each with the mark and the name of its line, above the chart](images/home-screen/chart.png)

_Chart panel_ has the last value of each line above the chart, in place of a legend. The
lines, their colours, the unit and the thresholds are the same as in the app. If there are
more lines than places, the last place has the number of the others, for example `+4`. A
low widget has one value and a chart without axes. The widget does not show annotations.

_Firing alerts_ is at least two cells wide on most phones. _Stat panel_ and _Chart panel_
are at least three cells wide, because a value with its unit does not fit into two cells
if the font of the phone is large. _Firing alerts_ and _Stat panel_ can be one cell high.
_Chart panel_ needs two cells.

If the space or the font size does not allow all parts, the value gets smaller, and the
other parts leave in this order: the reason of an old value, the time, then the title. In
a widget that is one cell high, the time of an old value takes the place of the title.
With the largest font of Android, a small stat widget has the name above its value and
shows fewer values. It shows several values only if you can tell their names apart. If not
even one name has space, it shows the first value of the panel without its name. In _Chart
panel_, the labels of the axes leave first and then the chart. TalkBack reads the title,
the values with their names and the time, also if they have no space. For a chart with
more than 8 lines, it reads the first 8 values and how many are left.

A tap on _Firing alerts_ opens the alerts, a tap on _Stat panel_ opens the dashboard, and
a tap on _Chart panel_ opens the panel in full screen. If the widget belongs to another
profile than the active one, the app changes to that profile.

## Refresh

The app refreshes the widgets and the tile about each 15 minutes. Android can delay
this, for example if the battery is low or if you did not use the app for some days.
The widget also changes when you load the alerts in the app.

The time of the value is at the bottom if the widget has space for it. In _Chart panel_,
it is next to the title. A value that is older than 30 minutes, or whose last refresh
failed, is grey and always has a clock:

![The widget Firing alerts in grey, with a clock and the text Old, 1:05 PM: Not refreshed](images/home-screen/old.png)

Do not rely on such a value. The text says why the refresh failed:

| Text                   | What to do                                                               |
| ---------------------- | ------------------------------------------------------------------------ |
| Not refreshed          | Android did not start the refresh. Open the app                          |
| Server not reachable   | Check the network. The app tries again with the next refresh             |
| Signed out             | Open the app and sign in again                                           |
| Not found              | The dashboard or the panel was deleted. Choose another one in the widget |
| Can only show metrics  | The query of the panel can return other data. Choose another panel       |
| Cannot show this panel | The app cannot calculate the panel. Open the dashboard to see the cause  |
| Server error           | Open the alerts or the dashboard in the app to see the error             |

If you sign out, or if the session ends, the app deletes the values of the profile. Its
widgets then show _Signed out_ without an old value. After you sign out, a widget with a
panel for which you chose variables must be set up again.

The value also goes away if the server refuses the request (status 403) or does not find
the dashboard or the panel (status 404). The widget then only shows _Server error_ or
_Not found_.

A chart with more than 100,000 values and times is too large for the widget, which then
shows _Server error_ although the panel works in the app. Choose a shorter time range in
the dashboard, or a panel with fewer lines.

A widget without any value shows only the reason. It never shows `0` if the app does not
know the number. If a small widget does not have space for the whole reason, it shows a
symbol. TalkBack still reads the reason, and a tap does the same as with the text:

| Symbol                     | Reason                                           |
| -------------------------- | ------------------------------------------------ |
| Plus                       | Tap to set up                                    |
| Crossed-out person         | No profile                                       |
| Crossed-out link           | No Alertmanager in the profile                   |
| Lock                       | Hidden by the app lock                           |
| Hourglass                  | No value yet                                     |
| Arrow that leaves a frame  | Signed out                                       |
| Crossed-out cloud          | Server not reachable                             |
| Magnifying glass with an x | Not found                                        |
| Exclamation mark           | Server error                                     |
| Crossed-out circle         | Can only show metrics, or Cannot show this panel |

## Quick Settings tile

The tile _Firing alerts_ has the number of the active profile. To add it, open the
Quick Settings, tap the button to edit them and drag the tile to the others. The tile
is on if at least one alert fires. An old number has the text _Old_ and its time in
front of it, and the tile is then off.

When you open the Quick Settings, the app refreshes a number that is older than 10
minutes. A tap opens the alerts. Android asks you to unlock the phone first.

## App shortcuts

Touch and hold the icon of the app to see its shortcuts. _Alerts_ and _New silence_
are always there. Below them are up to 4 starred dashboards of the active profile.
Many launchers show fewer of them. Drag a shortcut to the home screen to keep it
there.

The app reads the starred dashboards when you open the list of dashboards. If you star
a dashboard in Grafana, its shortcut is only there after you opened this list.

If you delete a profile, its shortcuts disappear. One that you dragged to the home
screen stays there in grey, and you must remove it yourself.

## App lock

The number of firing alerts stays visible if you enable the _App lock_, also on the
lock screen of the phone. The name of an alert is never on the home screen. To hide the
number, remove the widget and the tile.

The app lock has these other effects:

- _Firing alerts_ does not show the name of its profile.
- _Stat panel_ and _Chart panel_ only show _Hidden by the app lock_. The app deletes the
  stored values.
- The shortcuts to the dashboards disappear. One that you dragged to the home screen
  has the name _Dashboard_ instead of its title.

A tap still opens the alerts, the dashboard or the panel, but only after you unlock the
app. The setup of a widget must be unlocked too.
