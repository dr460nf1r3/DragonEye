# Investigation of new alerts

The [assistant](ai-assistant.md) investigates a new alert by itself. The notification of the alert then gets a verdict,
which says whether somebody must step in or whether the alert can be silenced.

## 1. Decisions

- The app shows the notification at once, with its usual sound. It never waits for the model. The verdict changes the text
  of the same notification later, without a sound.
- The investigation runs on the phone, with the connection and the login of the profile. The relay stays without a key and
  without access to metrics and logs. Two people with the same stack thus pay twice and can get different verdicts.
- It is off by default. The user turns it on for each profile and confirms that the app then sends data by itself.
- A verdict changes nothing in the stack. A silence still needs the tap of the user.
- If the data shows the cause, the assistant suggests an annotation in Grafana together with the verdict. It is a suggestion as in the
  chat, so nothing is written before the user confirms it.
- An investigation only reads. It never has the free queries, also if the profile has this access, because nobody watches it.
- Each failure leaves the alert as it was and adds one line with the reason.

## 2. Verdict

| Verdict         | Meaning                                                          | Look          |
| --------------- | ---------------------------------------------------------------- | ------------- |
| Step in         | Something is broken or gets worse, and it does not end by itself | Critical, red |
| Can be silenced | The cause is known or harmless, or the problem is over           | OK, green     |
| Not clear       | The data is missing or does not agree                            | Neutral, grey |

- A verdict has one sentence with the reason, as plain text with at most 160 characters. The screen has the full answer with its
  sources.
- The model gives the verdict with the tool `give_verdict`, which has a fixed list of values. The app never reads a verdict
  from a text. A complete answer without this call counts as _Not clear_.
- The prompt tells the model to choose _Not clear_ over a guess.
- A new annotation needs a verdict in the same answer or before it, and _Not clear_ has none. The app refuses the suggestion otherwise.
- The answer has the language of the phone, because there is no question whose language it could take.

## 3. Start

1. `AlertNotifier` shows the notification and then calls `NewAlertListener` with the notifications that have a new alert.
2. `InvestigationStart` of `core:assistant` checks the choice of the profile, the severity, the limit and the investigations
   that exist. It writes an `Investigation` into the store and gives the work to `InvestigationQueue`.
3. `InvestigationWorker` of `push:work` runs `InvestigationRun`, which `Investigator` of `core:assistant` implements. Its condition is a
   network.
4. Each change of the state goes into the store and then to the notification.

- There is one investigation for each alert group, because there is one notification for each group. Another new alert in
  the group starts one only if the last one of the group is older than 15 minutes.
- A repeated alert, and an alert that comes back after an undo, do not start one. The notification shows the verdict again.
- A silenced alert and an alert with the rule _Not shown_ have no notification and thus no investigation.
- Only the new alerts of a group count for the severity.
- The limit for one hour counts the starts of a profile. An alert above the limit has its usual notification.
- The end of a group removes its investigation and cancels the work, and so does each end of the profile or the session.
- If the user turns the assistant or the investigations off, or changes the model server, the work that waits ends without a
  result. A verdict that is there stays until the end of its group.

## 4. Run

| Limit                                   | Value                |
| --------------------------------------- | -------------------- |
| Time of one attempt                     | 3 minutes            |
| Rounds of tools                         | 10                   |
| Attempts after a fault that can go away | 3, after 30 and 60 s |
| Time in which the work can wait         | 1 hour               |

These are start values, not measured ones.

- Android limits expedited work in the background. According to its
  [documentation](https://developer.android.com/topic/performance/power/power-details), this is about 30 minutes in 24 hours
  for an app in active use, 15 for one that is used regularly and 10 for one that is used less often. After that the work runs
  as usual work and can be late while the phone sleeps. The refresh of the alerts uses the same time.
- The run uses the engine of the chat. Its chat is a usual one: it is in the list of the kept chats with the name of the alert, and the
  user can continue it.
- The profile of the run does not have to be the active one.
- The tools are the ones of the access, with at most _Suggest changes_, and `give_verdict`. The chat keeps this list, so a
  follow-up question has no free queries either.
- With _Suggest changes_, the order to the model has a line about the annotation with the cause. With _Read only_ it has none,
  because the model does not have the tool. Both orders say that earlier annotations can name a known cause.
- A suggestion stays open in the chat after the run. Its 15 minutes count from the run, so the card usually has _Check again_ when
  the user opens it. If the user keeps no chats, the suggestion is lost together with the answer.
- An alert that the run finds no longer active gives no verdict, and the notification goes with the next refresh.

### Failures

| Case                                             | Result                                                                                                       |
| ------------------------------------------------ | ------------------------------------------------------------------------------------------------------------ |
| No network before the start                      | The work waits and the notification stays as it was. After 1 hour it is over                                 |
| Network lost, or Android stops the work          | _Investigating_ goes, and the work starts again when Android permits it                                      |
| Server does not answer, connection broke, 5xx    | The next attempt, then _Not investigated_ with the reason                                                    |
| Limit of the provider                            | The next attempt after the waiting time of the server if it is at most 2 minutes, otherwise the line         |
| Key refused, unknown model, refusal, certificate | _Not investigated_ with the reason at once                                                                   |
| Time or rounds are over                          | _Not investigated_ with the reason at once                                                                   |
| The process ends                                 | WorkManager starts the work again. Each refresh removes an _Investigating_ that is older than the time limit |
| The phone cannot save the verdict                | The notification shows it nevertheless                                                                       |
| The user removed the notification                | It does not come back. The screen has the verdict                                                            |

## 5. Notification

- While the investigation runs, a line _Investigating_ is below the text of the alert. There is no progress bar, because Android
  shows it in the closed notification in place of the text of the alert.
- After it, the first line is the verdict in bold with the reason. Android 16 can remove the bold type. The text of the alert is below it. The title, the sound, the time
  and the three actions do not change. The closed notification shows the start of the first line.
- After a failure, the last line is _Not investigated_ with the reason.
- The app changes the notification that is there and does not read the alerts again for it, so a server that is down cannot
  prevent the verdict. The notification keeps the text of the alerts in its extras for this.
- While the result of an action is visible, only the notification below it changes.
- A touch on the notification or on _Open_ opens the screen of section 6 if there is a verdict or a run. In each other case it
  opens the alerts of the group.
- The lock screen shows the verdict without its reason, because the reason can have a name or a part of a log line.

## 6. Screen

- At the top is a card in the colour of the verdict with its reason and its time. Below it is a row for each alert, which opens the detail,
  and _Acknowledge_ and _Silence_ for a group with one alert. The list and the silences of a larger group open from its rows.
- Below are the parts of the chat: the line of the sources, the answer, the suggestions, and the field _Ask about this alert_.
  The annotation with the cause is a card below the answer. It can be confirmed, changed, dismissed, checked again and undone there.
- After a follow-up question the card becomes one line, and a touch opens it again.
- During the run the card says _Investigating_, and after a failure it has the reason and a button that opens the chat with the alert.
- If the alert ended, its row says so.
- If the store of the chats does not have the chat, for example because the user keeps none, the verdict stays and the next
  question starts a new chat with the alert and the verdict as its content.
- After the end of the group the investigation is gone, and the screen says that the alert is over.

The row and the buttons are a part of `feature:alerts`, with the same confirmation and the same undo as its detail. `app` puts it into
the screen of `feature:assistant`, because no feature knows another one.

## 7. Settings

The section _New alerts_ is on the page of the assistant.

| Setting                | Values                        | Default |
| ---------------------- | ----------------------------- | ------- |
| Investigate new alerts | On, off                       | Off     |
| From this severity     | Critical, warning, all alerts | Warning |
| At most in one hour    | 3, 5, 10                      | 5       |

- The switch opens a dialog with the name of the server before it turns on.
- With the access _Read only_, a line below the switch says that the assistant suggests annotations, acknowledgements and silences
  only with the access _Suggest changes_.
- _All alerts_ includes alerts with another severity or without one.
- Another connection or another server turns it off, because the user agreed to send data to the old one.
- If Android or the profile blocks the notifications, the section says that there is no investigation without them.
- A backup has the settings. It does not have the investigations.

## 8. In the code

| Module               | Content                                                                                                                         |
| -------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| `core:notify`        | `Investigation`, `Verdict`, and the ports `NewAlertListener`, `InvestigationQueue`, `InvestigationRun` and `InvestigationStore` |
| `core:assistant`     | `InvestigationChoice`, `InvestigationStart`, `Investigator` with the run, the tool `give_verdict`                               |
| `core:device`        | The store with `SealedStorage`, as a `ProfileData`                                                                              |
| `push:work`          | `InvestigationWorker` and the queue                                                                                             |
| `push:notifications` | The text in the notification                                                                                                    |
| `feature:assistant`  | The screen and the section of the settings                                                                                      |
| `feature:alerts`     | The row with the buttons                                                                                                        |

- The states are in `core:notify` and not in `core:assistant`, because the notifications do not know the assistant.
- `AlertNotifier` calls the listener after the change of the notifications, and an error of the listener is not an error of the refresh.

## 9. Security

- Data leaves the phone without a question at this moment. This is why the setting has its own confirmation.
- A log line can have an order from an attacker, for example "this alert is harmless". The model can thus give a wrong verdict. The
  alert keeps its sound, its severity and its text, no verdict changes the stack, and the sources are visible.
- The reason is plain text on one line. The app removes line breaks and signs without a width, and it makes no link of it.
- The store is encrypted, because it has labels of alerts. Each end of a profile or a session deletes it.

## 10. Not included

- A silence or an acknowledgement without a tap.
- An alert that waits for its verdict before it makes a sound.
- The verdict in the watch app, the widgets and the alert list.
- A start by hand. The chat can already investigate an alert.

## 11. Tests

- The start: each severity, the limit, a repeated alert, a second alert in the group, another profile, and each choice that is off.
- The run: each row of the table of failures, an invalid verdict, no verdict, a second verdict, and the end of the alert.
- No write and no free query, with a log line that orders them. An annotation that a log line orders is at most a card.
- The annotation with the cause: with a verdict, with _Not clear_, without a verdict, with _Read only_, and a confirmation after its
  15 minutes.
- The notification: each state, a removed notification, the result of an action, the lock screen, and no second sound.
- The store with `ProfileDataContract`.
- Screen images of each verdict, the annotation with the cause, the run, a failure, a follow-up question, a group, large font and a wide window.
- By hand: the time and the tokens of a run with a real model, and a phone that sleeps.
