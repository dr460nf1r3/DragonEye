---
title: Silences
---

A silence stops the notifications for all alerts that match its matchers, until
its end. The alerts still fire, and Alertmanager still has them. The app shows and
changes the silences of the Alertmanager in the active profile. Silences from other
tools, such as the web interface of Alertmanager or karma, are in the same list.

To change a silence, your Grafana account needs a role that can write to
Alertmanager. An account with the role Viewer can only read. The buttons are
visible for this account too, but Grafana refuses the change and the app shows
_Not permitted_.

## Silence list

To open the list, tap the crossed-out bell in the top bar of the alerts.

The list has three parts:

- _Active_ silences work now. The one that ends next is first.
- _Pending_ silences have a start in the future. The one that starts next is first.
- _Expired_ silences are over. Alertmanager deletes them after some days, 5 by
  default.

A silence with the mark _Acknowledgement_ has a comment that starts with `ACK!`.
This means that somebody has seen the alert and works on it. karma uses the same
prefix, so its acknowledgements also have the mark.

![The list with two active silences, one of them an acknowledgement, and one pending silence](images/silences/list.png)

Pull the list down to load it again. The app does not load it on its own while it
is on the screen, so a silence that ended a minute ago can still be shown as active.
[Without a connection](offline.md) the app shows the last list and its age.

### Extend, end or repeat a silence

- _Extend_ moves the end by 1 hour, 4 hours or 1 day. The time is added to the
  current end of the silence and not to the current time.
- _End now_ ends the silence without a question. If one of its alerts still fires,
  Alertmanager sends notifications for it again.
- _Silence again_ makes a copy of an expired silence, which ends after the chosen
  time.

After each of these actions, a message at the bottom has the button _Undo_ for some
seconds. The undo of an extension sets the earlier end again. An ended silence
cannot be started again in Alertmanager, so the undo of _End now_ makes a copy with
the same matchers, comment and end.

_Extend_ and _Silence again_ ask before they save if the silence matches more than 10
alerts (or the number in the [profile](profiles.md#rules-for-silences)), in the same way as the [form](#save). The undo does not ask.

15 minutes before a silence that you created ends, a notification offers to extend it or to
end it without opening the app. See
[Silence that ends soon](notifications.md#silence-that-ends-soon).

If the server is not reachable, the action fails with a message. The app does not
repeat it later. If the connection ends after the app sent the change, the message is
_No answer_, and the list is read again and shows if the change is saved.

### If you leave the screen

You do not have to wait for the answer of the server. If you close the list or the form
after you tap a button, the change continues, and the list is read again after it. A
change that succeeds gives no message then. If it fails or gets no answer, a message
appears above the screen that is open:

![The message "No answer about the silence" with the button Close above another screen](images/silences/late.png)

The message stays until you tap _Close_. If the silence matches more alerts than the
[profile](profiles.md#rules-for-silences) permits, the app cannot ask you any more. It saves nothing, and the
message says that the silence needs your confirmation. If another profile is active by
then, the message has the name of the profile. After a sign-out it is not visible.

The change ends with the app. If Android stops the app before the answer, there is no
message, so look at the list the next time.

## Create or edit a silence

Tap _New silence_ for an empty form, or tap a silence to edit it. If you have
[templates](#templates), _New silence_ offers them first. On a wide screen,
the form opens next to the list. If the silence is expired, the form creates a new
one with the same matchers and comment, and with you as the creator.

### Matchers

An alert must match all matchers of the silence. A matcher has the name of a label,
an operator and a value:

| Operator | Matches if the label                  |
| -------- | ------------------------------------- |
| `=`      | has this value                        |
| `!=`     | does not have this value              |
| `=~`     | matches the regular expression        |
| `!~`     | does not match the regular expression |

A regular expression must match the whole value, so `node` does not match `node-1`,
but `node.*` does. A label that an alert does not have counts as an empty value.
The matcher `zone=""` thus leaves out each alert that has the label `zone`. The form for an alert
can have such a matcher, see [Alerts with more labels](alerts.md#alerts-with-more-labels).
At least one matcher must not accept an empty value. Alertmanager refuses the
silence otherwise, because it would match every alert.

Below the matchers, the form shows how many alerts match now and the first three of
them. If the silence starts later, other alerts can fire by then. The number follows
each change of the matchers. Tap an alert to open it. A silence can also match no alert,
for example if you prepare it for planned work. The number contains the alerts that fired
when the form was opened.

![The form for a new silence with two matchers, which match 7 alerts](images/silences/form.png)

### Start and end

A new silence starts when you save it. For planned work, tap _Other time_ in the
section _Start_ and choose a date and a time in the time zone of the phone. The silence
is then in the part _Pending_ of the list, and Alertmanager starts it at this time. The
phone can be off at that time. _Now_ takes the choice back.

![The form with a chosen start and an end one hour after it](images/silences/start.png)

_1 hour_, _4 hours_ and _1 day_ count from the start of the silence. If you then change
the start, the end moves with it. _Other time_ in the section _End_ asks for a date and a
time, and this end does not move. The end of a silence that you edit does not move either,
until you tap one of the durations.

If the start that you chose is over when you save, for example because the form was open
for some time, the form says so at the field and saves nothing.

You can change the start of a pending silence, also to _Now_. The start of an active
silence cannot change, so its form has no section _Start_, and the durations count from
the current time. For another start, end the silence and create a new one.

### Comment and creator

The comment is mandatory in the app, so other operators know the reason. The creator
of a new silence is your name in Grafana. You can change it, and Alertmanager does
not check it.

### Save

If something is missing or wrong, the form shows the problem at the field and saves
nothing. If the silence matches more alerts than the
[profile](profiles.md#rules-for-silences) permits, which is 10 by default, the app shows the number and
asks before it saves. The app reads the alerts again for this, so the number can
differ from the one in the form. If the alerts cannot be read, nothing is saved.

If the [app lock](profiles.md#app-lock) is on, you must also unlock with your
fingerprint, your face or the screen lock of the phone after you tap _Silence_ in
this question. If you close the prompt or the unlock fails, nothing is saved. The
question then opens again and says why, and the form keeps your text.

After the silence is saved, _Undo_ ends it, or restores the silence as it was before
the change. If the undo gets no answer, you cannot tap _Undo_ again, because this could
create the silence twice. Look for it in the list instead.

If you change the matchers of an active silence, Alertmanager ends it and creates
another one. The old silence is then in the list as expired. The same happens if you change
the start of a pending silence to _Now_.

## Templates

A template is a silence for work that repeats, for example the reboot of a host. It has a
name, the matchers, a duration and a comment. It has no fixed end, and no creator. You are
the creator of each silence that you make with it.

To make a template, open the menu of a silence in the list or the menu of the form and tap
_Save as template_. Enter a name and change the rest if necessary. In the form, you can do
this before the silence is saved. A chosen end becomes the duration from the start to this
end.

![The form for a template with its name, one matcher and a duration of 30 minutes](images/silences/template.png)

_Other duration_ asks for a number of minutes, hours or days. The comment can stay empty.
The form of each silence from the template then asks for it.

As soon as you have a template, _New silence_ shows a list:

![The sheet with three templates and the button Empty silence](images/silences/templates.png)

Tap a template to open the form with its values. Nothing is saved until you tap _Silence_,
and the app asks in the same way as for other silences if it matches many alerts.
_Empty silence_ opens the empty form.

The menu of a template has _Edit_ and _Delete_. Neither of them changes the silences that
you made with the template.

The templates belong to the profile and to your user, and they are encrypted on the phone.
Alertmanager and other operators do not see them. They stay when you sign out. If you
delete the profile or change its Grafana URL, the app deletes them. A
[backup](backup.md) contains them.

## Problems

| Message                | Reason                                                                                                        |
| ---------------------- | ------------------------------------------------------------------------------------------------------------- |
| _Not permitted_        | Your Grafana account has no role that can change silences.                                                    |
| _Not found_            | The Alertmanager data source of the profile was deleted in Grafana. Choose one in the [profile](profiles.md). |
| _No Alertmanager_      | The profile has no Alertmanager data source. Tap _Open settings_ and choose one in the profile.               |
| _No longer available_  | The alert of the form does not fire any more, or Alertmanager deleted the silence.                            |
| _No network_           | The phone has no network. The form keeps your text, so you can save again.                                    |
| _Server not reachable_ | The phone has no connection to Grafana. The form keeps your text, so you can save again.                      |
| _No answer_            | The connection ended after the app sent the change. Look for the silence in the list before you save again.   |
