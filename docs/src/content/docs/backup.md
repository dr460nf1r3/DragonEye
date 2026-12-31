---
title: Backup and restore
---

A backup is one file with the profiles, the logins and the settings of the app. You can restore it on
the same phone or on another one, also in the other [flavor](install.md#choose-a-flavor). The app makes
no backup by itself, and the backup of Android does not contain its data.

![The section Backup of the settings, with the rows Create a backup and Restore a backup](images/backup/section.png)

## Create a backup

1. Open the settings and tap _Create a backup_.
2. Enter a password two times and tap _Choose a place_. If the [app lock](profiles.md#app-lock) is on, you
   must unlock first.
3. Choose a folder in the file picker of Android. The name of the file is
   `dragoneye-<date>.dragoneye`, and you can change it.

![The sheet for a new backup, with the switch for the encryption and two fields for the password](images/backup/create.png)

The folder can also be in a cloud, if the app of the cloud offers its folders in the file picker. In this
case the file leaves the phone, so do not turn off the encryption.

A later change in the app is not in the file. Create a new backup after you add a profile or change a
login.

## Encryption

By default the file is encrypted with your password (AES-256-GCM, with a key from PBKDF2). The app does
not store this password. If you lose it, nobody can restore the file, and there is no way to reset it. As
long as the old phone still works, create a new backup with another password.

If you turn _Encrypt with a password_ off, the file has your passwords, your tokens and the API keys of
your [model servers](assistant.md) as readable text. Anybody who gets the file can sign in to your servers
and use the models at your expense, so the app asks again before it creates the file.

![The sheet for a new backup without a password, with a warning that the file is not protected](images/backup/no-password.png)

If somebody else got such a file, do the following for each login and key in it:

- Change the passwords of the Grafana users.
- Revoke the service account tokens in Grafana.
- End the sessions at the OIDC provider.
- Ask the operator of the [relay](profiles.md#relay) for a new token.
- Revoke the API keys at the provider of the model, or on your own model server, and enter new ones in the
  settings of the assistant.

## Restore a backup

A restore replaces all profiles and all settings of the app. It does not add the profiles of the file to
the ones on the phone. If you want to keep what is on the phone, create a backup of it first.

1. Tap _Restore a backup_ in the settings. On a new phone, the button is also on the first page of the
   app.
2. Choose the file. The file picker shows all files, because Android does not know this type.
3. If the file is encrypted, enter its password and tap _Open the backup_. This takes a second or more.
4. Compare the date and the profiles. Until this step, nothing has changed on the phone.
5. Tap _Replace and restore_. If the app lock is on, you must unlock first.

![The sheet for the restore, with the date, three profiles and the warning that two profiles are replaced](images/backup/restore.png)

_With login_ means that the file has a login for this profile, and not that the server still accepts it.
You need to sign in to a profile _Without login_ after the restore.

The app then opens the active profile of the backup, and a message above the dashboards says that the
backup is restored. The settings are also the ones of the backup. For example, the app lock is on
afterwards if it was on in the backup. If the phone has no screen lock in this case, the app cannot be
unlocked after you leave it until you set one up in the Android settings.

![The message Backup restored above the dashboards](images/backup/restored.png)

The old profiles are deleted from the phone, but the app does not sign them out at the server, because the
file can have the same session.

## What is not in the file

- The [widgets](home-screen.md) and the data of the [watch](watch.md). A widget of a replaced profile needs
  a new choice.
- The data for the use [without a connection](offline.md). The app loads it again.
- The list of the [recent dashboards](dashboards.md#dashboard-list).
- The registration at the relay and the notifications that Android shows. The app registers again, and an
  alert that still fires can appear again.

The saved queries, the [query history](query-history.md), the
[templates for silences](silences.md#templates) and the chosen values of variables are in the file.

## Logins after a restore

A profile with a user and a password or with the token of a service account stays signed in, unless
somebody changed the password or revoked the token since the backup.

With OIDC it depends on the provider. Some providers, such as Authelia, replace the refresh token each time
the app uses it. The token in the file is then only valid until the old phone gets its next one, which
can be some minutes after the backup. In this case the profile is signed out after the restore. Open it
and sign in again. Its other settings are not affected.

If you use the backup on a second phone and keep the first one, both have the same session. A provider that
sees an old refresh token again can end the session on both phones. To prevent this, sign out on the
second phone and sign in again, so that it has a session of its own. The sign-out also asks the provider to
revoke the shared token, so you may need to sign in again on the first phone as well.

## If it does not work

![The message that the app could not write the file, with the button Choose a place](images/backup/not-written.png)

- _The app could not write the file there_: the storage is full, or the app of the cloud refused the file.
  Choose another place. You do not need to enter the password again.
- _Backup not saved_: Android ended the app while the file picker was open. Create the backup again. If an
  empty file is left at the place, delete it.
- _The password is wrong, or the file is damaged_: the app cannot tell the two apart. Enter the password
  again. If you are sure that it is correct, copy the file again from where you stored it.
- _Not a backup_: the file is damaged, is something else, or has more than 16 MB.
- _Backup of a newer version_: update the app on this phone and restore the backup again.
- _File not readable_: the app that stores the file did not give it. If the file is in a cloud, download it
  first and choose the downloaded file.
- _Backup not restored_: the phone could not write the data. Your profiles and settings are as before. Free
  some space and try again.

![The field for the password of the backup, with the message that the password is wrong or the file is damaged](images/backup/password.png)
