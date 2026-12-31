---
title: Test on a real watch
---

The tests of the project use a fake connection between the phone and the watch. Two emulators
cannot be paired either, because the image of the phone has no Play Store. Do these
steps on a real phone and a real watch with Wear OS 6 or later after a change of the
watch app, or of the modules `wear:phone` and `core:wear`.

## Install

Build both apps on the same machine, because the phone and the watch only exchange data if
the two apps have the same application ID and the same signature:

```sh
gradle :app:assembleFullDebug :wear:app:assembleDebug
```

Pair the computer with the watch, as described in [Install and update](watch.md#install-and-update).
Then install each app on its device, with the names from `adb devices`:

```sh
adb -s <phone> install app/build/outputs/apk/full/debug/app-full-debug.apk
adb -s <watch> install wear/app/build/outputs/apk/debug/app-debug.apk
```

If `adb` says `INSTALL_FAILED_UPDATE_INCOMPATIBLE`, an app with another signature is on the
device. Uninstall it first, which deletes its data.

## Steps

Sign in to two profiles, the active one with at least one firing alert, for example of the
[test stack](development.md#test-stack), and turn the app lock off.

| Step                                                                                                                                  | Expected result                                                                                                                     |
| ------------------------------------------------------------------------------------------------------------------------------------- | ----------------------------------------------------------------------------------------------------------------------------------- |
| 1. Open the app on the watch                                                                                                          | The alerts of both profiles, each with its name and the time of the data                                                            |
| 2. Swipe the app away on the phone, then tap _Refresh_ on the watch                                                                   | The time of both profiles changes                                                                                                   |
| 3. Add the tile and the complication                                                                                                  | Both have the number of the alert list                                                                                              |
| 4. Tap the tile and then the complication                                                                                             | The app opens                                                                                                                       |
| 5. Lock the phone. Acknowledge an alert on the watch                                                                                  | _Acknowledged_, and the silence is in Alertmanager                                                                                  |
| 6. Tap _Undo_ before the ring is empty                                                                                                | _Undone_, and the silence has ended                                                                                                 |
| 7. Silence an alert for one hour and wait for more than 10 seconds                                                                    | The offer goes away, the alert is silenced on both devices, and the numbers of tile and complication fall                           |
| 8. Tap _Open on phone_                                                                                                                | The phone opens the alert after you unlock it                                                                                       |
| 9. Turn off _Actions from the watch_ and acknowledge an alert                                                                         | _Turned off_, and no silence                                                                                                        |
| 10. Turn on the app lock on the phone while an alert is open on the watch                                                             | The names disappear, also the ones of the profiles. The numbers stay                                                                |
| 11. Turn off Bluetooth and Wi-Fi of the phone and tap _Refresh_                                                                       | _No phone_ or _No answer from the phone_. The old alerts stay                                                                       |
| 12. Wait for more than 40 minutes without a connection                                                                                | The tile says _Old data_, and the complication has a question mark                                                                  |
| 13. Connect again, then sign out of one profile on the phone                                                                          | _Signed out_ below the name of this profile, without an alert. The other profile keeps its alerts                                   |
| 14. Sign in again, open an alert on the watch, then change the active profile on the phone                                            | The alert stays. After a swipe back, the list has the same alerts as before                                                         |
| 15. Change the time of the watch by 5 minutes by hand, then acknowledge an alert                                                      | _Clocks differ_, and no silence                                                                                                     |
| 16. Correct the time, then uninstall the app of the phone                                                                             | _Nothing from the phone_ on the watch                                                                                               |
| 17. Install the app of the phone again and sign in. Add the complication to a watch face with a ring and to one with a wide field     | The ring has the colours of the severities and the total. The wide field has the name of the worst alert and the counts by severity |
| 18. Close the app, go to the watch face with the complication and cover the display with your hand until it dims. A tile does not dim | The numbers stay, and the eye is an outline. If the icon is missing, the watch face does not show the dimmed icon                   |
| 19. Open the app and cover the display again                                                                                          | The numbers of all profiles by severity and the time of the data, without an icon and without a name                                |

To test the files of a release, install these instead. They have passed through R8, and no other test
starts the watch app after this.

Do the steps 1 to 4 also with the largest font of the watch and in German.

No source says whether the phone and the watch exchange data if both apps are installed with
`adb`, or what Google Play services do with the data in step 16. If step 1 shows
_Nothing from the phone_, check that both apps have the same signature:

```sh
"$ANDROID_HOME"/build-tools/*/apksigner verify --print-certs <apk>
```
