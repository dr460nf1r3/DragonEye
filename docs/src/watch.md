# Watch

The app for Wear OS shows the alerts of the phone app on the watch. You can acknowledge
an alert there, or silence it for one hour. There is also a tile and a complication for the
watch face.

The watch needs Wear OS 6 or later and the version of the phone app with the Google
libraries. The version without them has no connection to a watch.

The watch has no login. It gets the alerts from the phone and makes no request to your
server, so the phone needs the network or the VPN and not the watch. If the watch is not
near the phone, the alerts can go through servers of Google. They are encrypted from end to
end.

## Install and update

Each release has the watch app as the file `dragoneye-<version>-wear.apk`. The phone cannot install
it on the watch, and neither can an F-Droid client or Obtainium. You need a computer with `adb` in
the same network as the watch.

Do not install this file on the phone. It has the application ID of the phone app, so Android can
take it as an update and replace the phone app.

1. Install the phone app of the same release from any
   [source](install.md#choose-a-source). It must be the flavor `full`. If you built the phone app yourself, build
   the watch app on the same machine, because two apps with different signatures do not find each
   other.

2. Download the file of the watch app and [check it](releases.md#check-a-downloaded-file).

3. On the watch, open the settings, tap the build number seven times to turn on the developer
   options, and turn on wireless debugging there. Choose to pair a new device. The watch then
   shows an address and a code:

   ```sh
   adb pair <address of the pairing>
   ```

4. Connect with the address that the page of wireless debugging shows, and install the file:

   ```sh
   adb connect <address of the watch>
   adb -s <address of the watch> install -r dragoneye-<version>-wear.apk
   ```

5. Turn wireless debugging off again.

To update the watch app, repeat this with the file of the new version. Update both apps together. If
the phone finds a new version and your watch has the app, the phone shows the name of the file for
the watch. It shows the name again after the update of the phone app.

![The card about a new version on the phone, with the name of the file for the phone and of the one for the watch](images/watch/update.png)

If `adb` says `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, the watch has an app with another
signature. Uninstall it first. The watch gets its data from the phone again.

## Alerts

![The alert list on the watch, with a critical alert at the top](images/watch/alerts-round.png)

The list has the alerts of one profile, with the worst severity first. It starts with the
profile that is active on the phone. If the phone has more than one profile, tap the
name at the top to choose another one. The watch does not keep this choice after the app
was closed.

The phone sends at most 50 alerts. If there are more, the end of the list says for
example "Shows 50 of 73".

The watch only says _No alerts_ if the phone read the alerts in the last 30 minutes. In each
other case it says what is missing, see [Problems](#problems).

Tap an alert to see its start, its summary and the labels that say where it is.

![An alert on the watch with severity, start, summary and instance](images/watch/alert-round.png)

When the watch dims its display, the app only shows the number of alerts by severity and the time of the
data, because other people can see it. Touch the display to get the list or the alert back.

![The dimmed display with 1 critical alert and 12 warnings](images/watch/ambient-round.png)

## Actions

![The end of an alert with the buttons Silence 1h, Open on phone and Acknowledge](images/watch/actions-round.png)

- _Acknowledge_ silences the alert for the time in the
  [profile](profiles.md#rules-for-silences), which is 30 minutes by default.
- _Silence 1h_ silences it for one hour.
- _Open on phone_ opens the alert in the phone app. If the phone is locked, unlock it to see the alert.

The phone does the work, so it must be on and connected. It can be locked, but the watch
must have a screen lock and be unlocked. To forbid the actions, turn off
[Actions from the watch](notification-settings.md#watch) on the phone.

After an action you can tap _Undo_ for 10 seconds. The ring at the edge shows how much of
this time is left. To end the silence later, use the list of [silences](silences.md) on the
phone.

![The watch says Acknowledged. A ring shows the time that is left for Undo](images/watch/undo-round.png)

If the silence would match many alerts, the watch says _Confirm on the phone_ and changes
nothing.

If the connection breaks during an action, the watch cannot know whether the phone did it:

![The watch says No answer from the phone, and that the change may be saved or not](images/watch/no-answer-round.png)

Look at the alert on the phone before you do it again. The watch has no action for this
alert until the phone sends newer data.

## Tile

![The tile with 2 critical alerts and 12 warnings, and the name of the worst alert](images/watch/tile-round.png)

The tile shows the active profile of the phone: the number of alerts by severity, the name
of the worst alert and the time of the data. Silenced alerts are not in the number. To add
the tile, touch and hold a tile on the watch and tap the button to add one. A tap on the
tile opens the app.

## Complication

The complication _Active alerts_ has the number of the alerts that are not silenced. To add
it, edit the watch face and choose DragonEye for one of its places. The watch face must have
a place for a short text. A question mark after the number, for example `12?`, says that
the number is old. A dash says that there is no number, or that the last number was zero and is
old.

## Refresh

The phone sends new alerts to the watch whenever it reads them, also for its widgets and
its [background updates](background-updates.md). The app on the watch asks the phone for
new alerts when you open it and the shown ones are older than a minute, or when you tap
_Refresh_.

Alerts older than 30 minutes are marked as old. Do not rely on them:

![The alert list with the text Old, and the reason No phone](images/watch/old-round.png)
![The tile with the text Old data and the date](images/watch/tile-old-round.png)

## App lock

While the [app lock](profiles.md#app-lock) of the phone is on, the watch only gets the number of alerts by
severity. It has no names and no actions, and the profiles have numbers.

![The number of alerts by severity, and the text that the app lock is on](images/watch/app-lock-round.png)

## Problems

![The watch says Signed out. Sign in on the phone](images/watch/signed-out-round.png)
![The watch says Nothing from the phone](images/watch/no-phone-round.png)
![The watch says Alerts not read](images/watch/not-read-round.png)

| Text                       | What to do                                                                                                                                           |
| -------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| Signed out                 | Sign in on the phone. After a sign-out, the phone removes the alerts from the watch                                                                  |
| Nothing from the phone     | Connect the watch with the phone, open the app there and add a profile                                                                               |
| No phone                   | The phone is not connected, or the app is not on it                                                                                                  |
| No answer from the phone   | Check that the phone is near. After an action, look at the alert on the phone first                                                                  |
| Answer lost                | The phone sent the change to the server and got no answer. Look at the alert on the phone before you do it again                                     |
| Alerts not read            | The phone has not sent the alerts of its active profile. Tap _Refresh_                                                                               |
| Watch error                | The watch cannot read its own data and tries again. If this does not end, restart the watch                                                          |
| Old data                   | The alerts are older than 30 minutes. Tap _Refresh_                                                                                                  |
| Not all alerts             | The watch has at most 50 alerts. Look at the phone for the others                                                                                    |
| Another profile            | The alert belongs to a profile that the watch does not show. Choose this profile in the list                                                         |
| Phone could not send       | The server answered, but the alerts did not get to the watch. Tap _Refresh_ again                                                                    |
| Clocks differ              | The times of the watch and the phone differ by more than one minute, or the action needed longer to get to the phone. Correct the time and try again |
| Server not reachable       | Check the network and the VPN of the phone                                                                                                           |
| Server error               | The phone got an error from the server. Open the app on the phone to see more                                                                        |
| Not permitted              | Your account of Grafana cannot create silences. An administrator of the server can change this                                                       |
| Watch is locked            | Unlock the watch and try again                                                                                                                       |
| No screen lock             | Set up a screen lock in the settings of the watch. Without one, everybody who holds the watch could silence alerts                                   |
| App lock is on             | Do the action on the phone, see [App lock](#app-lock)                                                                                                |
| Names are missing          | The app lock of the phone was turned off, and the phone has not read the alerts again. Tap _Refresh_                                                 |
| Turned off                 | Turn on [Actions from the watch](notification-settings.md#watch) on the phone                                                                        |
| Update the watch, or phone | The two apps have different versions. [Install](#install-and-update) the same version on both                                                        |

If you remove the phone app, the watch deletes the alerts when it sees that no phone has the app any more.
