# Backup and restore

The app writes its profiles, logins and settings to one file, and reads them from it again on the same or another phone.

## 1. Decisions

- The file has everything that the user entered or chose, with the logins.
- The encryption with a password is on by default. If the user turns it off, the app names the risk and asks again,
  because anybody with the file can then use the logins and the keys of the model servers.
- The user chooses the place with the file picker of Android. The app gets no permission for the storage and makes no
  request to a cloud service.
- A restore replaces the profiles and settings of the phone. It does not merge, because two profiles for the same stack
  would then have different logins and settings.
- A restored profile gets a new `ProfileId`. The restore can thus write all its data next to the data of the old
  profiles, and an end of an old profile that is still pending (section 4.7 of the [base specification](../spec.md))
  can never delete a restored one. The file has no ID.
- The Android backup stays off (section 10 of the base specification). The Keystore key never leaves the phone, so a copy
  of the encrypted files is of no use on another phone.

## 2. Content

| Part                                               | In the file | Reason                                                    |
| -------------------------------------------------- | ----------- | --------------------------------------------------------- |
| Profiles and the active one                        | Yes         |                                                           |
| Sessions of all login methods, tokens of the relay | Yes         |                                                           |
| Saved queries and query history                    | Yes         |                                                           |
| Silence templates                                  | Yes         |                                                           |
| Chosen values of dashboard variables               | Yes         |                                                           |
| Notification rules and choices of each profile     | Yes         |                                                           |
| Refresh in the background of each profile          | Yes         | Without the last run.                                     |
| Connections to a model with their keys             | Yes         | Without a connection that no request can use.             |
| Assistant of each profile: connection, prompt      | Yes         | Also the access and whether chats are kept.               |
| Appearance, app lock, logs, offline, updates       | Yes         | Of the updates only the answer of the user.               |
| Alert list                                         | Yes         | If it shows all profiles together.                        |
| Registration at the relay, shown notifications     | No          | They belong to one phone. The app registers again.        |
| Chats with the assistant                           | No          | They have copies of server data, and only 20 are kept.    |
| Widgets and data for the watch                     | No          | Android gives each widget a number on one phone.          |
| Dashboards that were open last                     | No          | The user did not choose them, and they fill again.        |
| Offline snapshots                                  | No          | They are copies of server data. The app loads them again. |
| A login that waits for the browser, pending ends   | No          | They belong to one process or one phone.                  |

A widget of a replaced profile loses its choice, as after the deletion of the profile.

If a profile in the file names a connection that the file does not have, the assistant of this profile is off after the
restore. The parts of the profiles are written before the settings, so the store checks this at each read and not at the
restore.

## 3. Format

The file is one JSON document with the name `dragoneye-<date>.dragoneye`.

| Key       | Content                                                                                     |
| --------- | ------------------------------------------------------------------------------------------- |
| `format`  | The version of the format, 1. The app refuses a newer one and says that it needs an update. |
| `key`     | The salt and the number of rounds. Absent without a password.                               |
| `sealed`  | With a password: the nonce and the encrypted content in Base64.                             |
| `content` | Without a password: the content.                                                            |

The content has the version of the app, the time, the settings by the name of their part, and a list of the profiles. Each
profile has its entry and its own parts by their names.

- The encryption is AES-256-GCM. The key comes from PBKDF2 with HMAC-SHA256, 600,000 rounds and a random salt of 16
  bytes. The version, the salt and the number of rounds are the associated data, so nobody can change them.
- The app refuses a file that asks for more than 10 million rounds or that has more than 16 MB, before it calculates a
  key. Such a file could otherwise stop the app.
- The password is normalized to NFC, because two keyboards can give two forms of the same letter.
- After the app wrote a backup, it reads it again in memory. A backup that it could not read is an error, because the user
  would otherwise find out only on the next phone.
- A setting that the file does not have stays as it is on the phone.
- PBKDF2 is in Android. Argon2id resists an attack with graphics cards better, but needs one more library. The version of
  the format permits a later change.
- A wrong password and a changed file give the same error, because AES-GCM cannot tell them apart.
- A key that the app does not know is ignored, so a new part needs no new version. A change that an older app would read
  in a wrong way needs one.

## 4. Parts

`core:backup` has the format, the encryption, the order of a restore and two contracts:

- `SettingPart` is a setting of the phone. It is read and replaced as a whole.
- `ProfilePart` is what one store has for one profile. It is read for one ID and written for a new one.

Each store gives its content as a serializable type and never sees the file. If only a part of the stored type is in the
backup, this type is a separate one. The parts are in two Hilt sets, as `ProfileData` is. The logins are two parts of
`core:auth`, one for the session and one for the token of the relay. They are the only way for a token to leave this
module. Only `core:backup` reads these parts, and it knows only their JSON.

Anybody can write a file without a password, so each part checks its content with `isValid`, with the same rules as the
screens. For example, the addresses of a profile must be HTTPS without a user, a query or a fragment, the relay must not
be the Grafana server, and a token must be possible in an HTTP header. One wrong value makes the whole file unreadable
before the first write.

If the vault with the logins cannot be read, the app creates no backup. The file would otherwise have no logins, and
nobody could see this. A session that the server ended or that belongs to another Grafana URL is not in the file.

`BackupPartTest` finds a file of `SettingsFiles` or `SealedStorage` that has no part with its name and no reason for it. The files for other apps are in the cache and live for one hour, so they are not a part.

## 5. Restore

1. The app reads the file, decrypts it, decodes all parts and checks them. An error ends the restore, and nothing was
   written.
2. `RestoreJournal` saves the old IDs, the new IDs, the old settings and a random mark. The journal has no login,
   but the old settings have the keys of the models. The app thus encrypts it with the key of the encrypted files.
3. Each `ProfilePart` writes the data of the new IDs. No screen can see them, because no profile has these IDs yet.
4. Each `SettingPart` replaces its setting.
5. The phone leaves the relays of all old profiles at the same time while it still has their tokens. A relay that does
   not answer does not stop the restore. The app waits at most 5 seconds.
6. One write replaces the list of the profiles, the active one and the mark. From here on the restore is valid.
7. The old profiles end with `ProfileEnd.DELETED`, so each store deletes their data. The app repeats a deletion that
   fails, as for each other profile.
8. The journal is deleted, as soon as the data of all old profiles is gone.

If a step before 7 fails, the app writes the old settings again, and the new IDs end with `DELETED`. The old profiles and
their data were never touched, and the phone registers at their relays again.

The start of the app reads the journal in `StartRepair`. If `profiles.json` has the mark of the journal, the app completes
the restore, otherwise it takes it back. The mark decides and not the IDs, because the user can delete a restored profile
before the next start. The push, the offline data and the app lock wait for this step. The lock of the backup could otherwise open the
app although the restore is taken back.

If the storage is too full to write the old settings again, the journal stays and the next start tries it again. The app
also does this before each backup and each restore, so no journal replaces one that is still necessary. If only the
deletion of the new data fails, the journal stays without the settings, because the user can change them in between.

If the Android Keystore is busy, the journal cannot be read, and the app tries it again at the next start. If the key of the
encrypted files is lost, the journal is lost too. The profiles and settings then stay as the process left them. A version
before the assistant wrote the journal without encryption. The app still reads such a journal.

The restore does not sign out the old profiles at their server, because the file can have the same session.

## 6. Logins after a restore

- A user with a password or a service account token stays signed in.
- An OIDC provider can replace the refresh token at each use, as Authelia does. The token in the file is then only valid
  until the next refresh of the old phone. The profile is _Signed out_ after the restore, and the user signs in again.
- If two phones use the same refresh token, a provider can end both sessions. The page about the backup says this.

## 7. Behaviour

- _Create a backup_ and _Restore a backup_ are rows in the section _Backup_ of the settings. The first one opens
  a sheet. The second one opens the file picker, and its sheet comes with the chosen file.
- The app makes the backup before the file picker opens. The password is thus gone by then, and an error leaves no empty
  file. If the process ends while the picker is open, the next one deletes the empty file and says that there is no backup.
- With the app lock on, both need an unlock through `DeviceUnlock`. The file has the logins, and a restore can turn the
  lock off.
- The sheet for the restore first shows the date, the version and the profiles of the file. Nothing changes before the
  user confirms.
- A file that cannot be read changes nothing, so it never turns the app lock off.
- `RestoreRun` belongs to the process, because the app closes all screens when the active profile changes. The start screen
  then says that the restore is complete.
- The welcome page also offers _Restore a backup_.
- If the app cannot write the file, it deletes the incomplete one.
- A password is never in the saved state of a screen or in the log.

## 8. Tests

- A backup and a restore on another phone give the same state, for each part and each login method.
- A wrong password, a changed byte, a cut file and a newer version change nothing on the phone.
- The file with a password has no readable name, address or token.
- A write that fails at each step leaves the old state. The end of the process at each step leaves the old or the new
  state, and never a part of both.
