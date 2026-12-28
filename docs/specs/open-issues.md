# Open issues

This is the list of known issues of the [follow-ups](README.md) that were not corrected before their branch was
merged. Remove an entry in the commit that corrects it.

- **High**: wrong or lost data, a wrong statement about an alert, or a crash.
- **Medium**: a function fails in a case that a user can meet.
- **Low**: a small defect of the display, or a case that is rare.

The section [Not verified](#not-verified) has what no test on the JVM can show.

## Loki logs

- **Low** `core:model` `VisibleText.kt`: two names can still look equal if they have letters of different scripts with the
  same picture, a joiner or a variation selector where an emoji or a script needs it, or if they only differ behind the
  cut and have the same length.

## Annotations

- **Medium** `data:prometheus` `ProxyAlertStates.kt`: if more than 500 alerts were active in the time range, one that is
  firing can be missing, because Prometheus chooses the series that it returns. The app shows a notice.
- **Low** `core:chart` `EventMarks.kt`: the marks appear after the chart when a dashboard opens, so the height of the plot
  changes one time.
- **Low** `feature:silences` `SilenceFormViewModel.kt`, `SilenceListViewModel.kt`: a write ends if the user closes the screen before
  the server answers. Whether each write is affected is not checked.
- **Low** `core:ui` `LabelChips.kt`: shows the labels of the server without the rule for hidden signs.

## Not verified

These items have no proof, because they need a device or a service that the test stack does not have:

- The app has not run on a real phone. The end-to-end test runs it in an emulator.
- TalkBack, the haptics and the gestures are only tested as semantics on the JVM.
- The regular expressions for hidden signs, dashes and accents ran on the JVM. Android compiles them with ICU, which can
  read a class of characters in another way.
- A push through Firebase, and a login with another OIDC provider than Authelia.
- A release that is signed with the real keys, and the F-Droid repository on GitHub Pages.
- The baseline profile, which needs a recording on a device.
