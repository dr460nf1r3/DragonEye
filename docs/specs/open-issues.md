# Open issues

This is the list of the known issues of the app and its [follow-ups](README.md). Remove an entry in the commit that corrects it.

- **High**: wrong or lost data, a wrong statement about an alert, or a crash.
- **Medium**: a function fails in a case that a user can meet.
- **Low**: a small defect of the display, or a case that is rare.

There is no known issue at the moment. The section [Not verified](#not-verified) has what no test on the JVM can show.

## Not verified

These items have no proof, because they need a device or a service that the test stack does not have:

- TalkBack, the haptics and the gestures are only tested as semantics on the JVM.
- The regular expressions for hidden signs, dashes and accents ran on the JVM. Android compiles them with ICU, which can
  read a class of characters in another way.
- The refresh in the background with the real WorkManager and the energy saving of a phone. The tests run its work directly.
- The limits of the kept data (16 MiB for an entry, 64 MiB for all) come from generated data and not from a real stack.
- The scroll on a device: the log screen with 10,000 lines, a heatmap with 250 × 160 cells, and a dashboard with many panels.
- The live tail on a phone: a log with 100 lines per second, the change between Wi-Fi and mobile data, the battery for 10
  minutes, the screen that stays on, and TalkBack. A nginx without the headers for WebSockets, and a connection that stays
  open until the time limit of Loki, are only tested with the answers that Loki and Grafana give.
- A login with another OIDC provider than Authelia and GitLab.
- A push through a real UnifiedPush distributor, and the notification actions on the lock screen of a phone. It is not
  known if push services other than ntfy accept a VAPID signature without a contact address.
- The [investigation of new alerts](alert-investigation.md) with a real model on a phone: its time and its tokens, the delay
  while the phone sleeps, and if Android keeps the bold type of the verdict.
- The look of the Live Update of a silence, and how late WorkManager starts it in Doze.
- The installation and the update with Obtainium, and the login while both flavors are installed.
- The memory of the relay (`-Xmx128m`) with 1,000 devices that have matchers.
- The effect of the baseline profile on the time of the first start. No benchmark measures it.

## Verified on devices

These items work on real devices, tested by hand from 2026-12-29 to 2026-12-31. No automatic test covers them:

- The app runs.
- The watch app runs, and data goes through the real Data Layer. The steps 1 to 16 of
  [the watch test](../src/content/docs/watch-test.md) passed on a real watch, and the complication
  works there with the ring. The watch face that crashed with 0.3.0 does not crash with 0.3.1.
- The OIDC login with Authelia, and with GitLab, which needs the redirect URI with two slashes (section 4.1 of the
  [specification](../spec.md)).
- The F-Droid repository on GitHub Pages.
- A push through Firebase.
- The release.
