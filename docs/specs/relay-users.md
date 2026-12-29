# Relay for more than one user

The relay knows its users. Each device belongs to a user, and the operator can limit what a user gets.

## 1. Decisions

- Each user has an own relay token, which the operator creates with a command. This is the same for each login method of
  a profile, also for OIDC. The relay has no login with OIDC (section 12).
- Each device belongs to one user, with a limit per user. A command removes a user.
- The user sets label matchers for a profile. The relay and the phone apply them to the device.
- The operator can set matchers per user and per group. The user cannot widen them (section 6).
- The operator defines the groups in the configuration of the relay and puts users into them with a command.
- A relay can also have one access token that all users share. Its devices belong to the user `shared`. This is for
  installations from before the relay had users, and it has no end date.

## 2. Reference sources

- A counter for each user and minute needs few lines, so the relay does not use `ktor-server-rate-limit`.
- Alertmanager 0.35.1 (Apache-2.0): the notation of the matchers, which `core:alerts` reads.
- No code is ported, so `NOTICE.md` has no entry.

## 3. Login at the relay

### 3.1 Tokens

- A relay token has 256 random bits. The command shows it one time, and the operator gives it to the user.
- The relay stores only the SHA-256 hash of the token. The token is random, so a slow hash adds nothing.
- The user enters the token in the profile. The app never sends a login of Grafana to the relay.

### 3.2 Order of the checks

The relay reads `Authorization: Bearer` and uses the first match:

1. The shared access token, if `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE` is set and the user `shared` exists.
2. The token of a user, which the relay finds by its hash.

No match gives 401. One function does this for all paths of the app, and it gives the user to the route. A route cannot
read the devices or the history without a user. The webhook keeps its own secret.

### 3.3 Limits

- Requests: 120 per minute for each user, then 429 with `Retry-After`. The history permits 2 queries at the same time
  for each user, and a third one gets 429 too.
- Devices: `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`, default 10. The operator can set another limit for one user.
  `DRAGONEYE_RELAY_MAX_DEVICES` is the limit of the relay. A known device can always change its endpoint.
- The user `shared` has only the device limit of the relay and no limit of requests or queries, because all its phones
  are one user. The operator can also set a device limit for it.
- The relay does not limit wrong tokens by address, because it sees only the address of the reverse proxy. A wrong token
  costs one hash and one read of an index.

## 4. Data

Migration 3 of `RelayDatabase` adds the users in one transaction. An older relay does not open the database after it, so
the user documentation asks for a backup first.

- `relay_user`: `id`, `name`, `login`, `token_hash`, `groups`, `matchers`, `max_devices`, `created_at`, `seen_at`.
  - `login` is the kind of login, `SHARED` or `TOKEN`. Only a user with `TOKEN` has a `token_hash`.
  - `name` and `token_hash` are unique. The relay never uses an `id` again.
  - `groups` is a JSON list of names, and `matchers` is a JSON list of `LabelMatcher`. Both are empty at first.
- `device`: has `user_id`, which refers to `relay_user` and deletes with it, and `matchers`. The migration copies each
  device to the user `shared`, with its ID, its endpoint and its time.

The migration reads the version of the database in its own transaction, so the service and a command that start together
do not run it twice. The relay writes `seen_at` once per minute and user at most, and a failure of this write does not
refuse the request.

The migration creates the user `shared` with the kind `SHARED`. No command and no start of the relay creates it again.

When a user enters an own token, the next registration moves the device from `shared` to this user. A device of another
user does not move. The relay answers 409 for its ID, and the app makes a new ID. The app removes the device with the
old token before it saves a new token.

If the operator removes the access token file, the devices of `shared` stay in the database but get no message. The
relay writes their number to the log at its start. The relay deletes a device after 30 days without a registration.

## 5. Operation

### 5.1 Commands

`dragoneye-relay` without arguments starts the service. With arguments it changes the database and ends:

- `user add <name> [--token-file <path>] [<limits>]`: creates a user and a token. It writes the token to a new file with
  the mode 0600, or else to the standard output. The limits apply from the start.
- `user limit <name> <limits>`: changes only the limits that it names.
- `user token <name> [--token-file <path>]`: makes a new token and removes the devices of the user, because the reason
  can be a lost phone. The old token is not valid any more. The phones register again when the user enters the new
  token.
- `user list`: the name, kind of login, groups, matchers, number and limit of the devices (`1/3`) and time of the last
  request.
- `user remove <name>`: section 5.3.

`<limits>` are these options:

- `--group <group>` and `--matcher <matcher>`, each one time or more. They replace the list of the user. The notation of
  a matcher is the one of Alertmanager, for example `team="db"`.
- `--no-groups` and `--no-matchers` make the list empty.
- `--max-devices <n>` sets the limit of devices, and `--max-devices default` removes it.

The commands need `DRAGONEYE_RELAY_DATABASE`, and `DRAGONEYE_RELAY_GROUPS_FILE` if groups exist. They refuse a group
that is not in this file, a matcher that is not valid and a second user with the same name. They refuse the name
`shared` for a new user and a new token for `shared`, because its token is in the access token file.

A command also refuses a database file that does not exist, because the service makes it. A name has 1 to 64 letters,
digits or characters of `._@-` and starts with a letter or a digit. The token goes to the standard output only after the
end of the transaction. A token file is made before the end and deleted after a failure, so a full disk leaves no user
whose token nobody knows.

The commands run as the user of the service while the service runs. The relay reads the user for each request and each
message, so a change applies at once. A token is never an argument, because other users of the machine can read the
arguments of a process.

### 5.2 Settings

- `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`: optional. New installations leave it out.
- `DRAGONEYE_RELAY_GROUPS_FILE`: optional. A JSON object, in which a key is a group and its value is a list of matchers
  in the notation of Alertmanager. An empty list permits all alerts. The file has no secret.
- `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`: from 1 to 1000, default 10.

The relay does not start if a matcher in the groups file is not valid. The error names the setting, the kind of the
error and the positions of the group and of the matcher in the file. It has no name and no matcher, because it goes into
the log (section 9). A change of the file needs a restart of the relay. If a user has a group that the file does not
have, the relay writes the ID of the user to the log at its start.

The NixOS module has `maxDevicesPerUser` and `groups`, which is an attribute set of lists. `accessTokenFile` can be
null. The module also installs the command `dragoneye-relay-user`, which runs `dragoneye-relay user` as the user of the
service with its settings. The module has no option for a token of a user, so no token gets into the Nix store. The
command changes the user with `setpriv`, because `systemd-run` and `sudo` write the arguments and thus the name of a
user to the journal.

### 5.3 Removal of a user

- One transaction deletes the user, the token and all devices. The next request with this token gets 401.
- The fan-out reads the device and its user from the database before each attempt, also before the first one. A message
  that waits for another attempt is thus not sent. The check comes after the wait for a free connection. It compares the
  endpoint and the user too, so a device that moved to another user does not get the message of the first one.
- The fan-out also reads the limits of the user again before each attempt. A message that waits keeps the labels of its
  alerts for this, and loses the names of the alerts that the operator does not permit any more. It is not sent if no
  name is left. A message for more than 100 alerts is still sent, because it also stands for alerts without a name.
- The relay cannot call back a request that is already on its way to a push service.
- `user remove shared` deletes the devices of the shared token. The relay then refuses this token, also if its file is
  still there.

## 6. Filter

### 6.1 Definition

The function `m(a)` is true if the matcher `m` matches the labels of the alert `a`. A label that does not exist has an
empty value, as in Alertmanager. A matcher that is not valid matches nothing.

- A list of matchers matches if all of them match. An empty list matches each alert.
- `own(u, a)`: the list that the operator set for the user `u`.
- `groups(u, a)`: true if `u` has no group, or if the list of at least one group of `u` matches. A group that is not in
  the configuration matches nothing.
- `operator(u, a) = own(u, a) and groups(u, a)`.
- `device(d, a)`: the list that the user set for the device `d`.
- The relay sends `a` to `d` only if `operator(u, a) and device(d, a)`.

The user controls only `device`, and it can only take alerts away. The result is thus always a subset of `operator`,
also for the negative operations `!=` and `!~`. The relay never compares two matcher lists with each other.

A second group can give a user more alerts, and an own list can only take alerts away. If the operator deletes a group
from the configuration, a user who has only this group gets no alert. An error in the configuration thus does not open
the filter.

### 6.2 Types

- `AlertScope` in `core:alerts` has a list of alternatives, and each one is a list of matchers. An alert is in the scope
  if one alternative matches. No alternative means no alert. One empty alternative means each alert.
- The scope of a user has one alternative for each of the configured groups, with the matchers of the group and the own
  list. A user without a group has one alternative, which is the own list.
- `AlertScope.limitedTo(matchers)` adds the matchers to each alternative. There is no function that adds an alternative.
- A list has at most 50 matchers, and a value has at most 1,000 characters. The relay answers 400 for more or for a
  matcher that is not valid. The regular expressions are RE2/J, so a pattern of a user cannot block the relay.
- The regular expressions of one list have at most 5,000 compiled steps. A value of 994 characters with repetitions such
  as `x{1000}` has 142,002 steps, which need 9.5 MB, and 50 of them would fill the memory of the relay (128 MiB).
- The relay does not compile a regular expression of more than 1,000 characters, also not in a query for the history.
  RE2/J needs up to 969 MB before it refuses one of 48,000 characters.

### 6.3 Where it applies

- Push: The fan-out builds the message of each device from the alerts in its scope. A device without such an alert gets
  no message, so it also does not see that something happened. The end of an alert has the same rule.
- History: The relay applies `operator` to each query, also to a query with a fingerprint. The device matchers do not
  apply. A page after an entry outside the scope is empty, because it would tell when that alert started.
- Phone: The app applies the device matchers to each notification, so they also work without a relay and with an older
  relay. It applies the scope of the operator only to a refresh that can show each alert, for example after a message
  that stands for more than 100 alerts, because the app then reads all alerts from Alertmanager. The relay already
  checked an alert that a message names. The account on the phone can be older than a change of the operator, and would
  hide such an alert.

The filter limits what the relay gives to a user. It does not limit Grafana. A user who can read Alertmanager through
Grafana sees all alerts in the alert list of the app. The user documentation says this.

## 7. Interface

- `GET /api/v1/account`: answers a `RelayAccount` with the name, the number of devices, the limit of devices, the
  `AlertScope` of the user, and whether the token is the shared one.
- `PUT /api/v2/devices/{id}`: registers a device. The body is a `DeviceRegistration` with the endpoint and the matchers.
- `PUT /api/v1/devices/{id}`: for older apps. It registers a device without matchers.
- `DELETE /api/v1/devices/{id}`: removes only a device of the own user. For the device of another user it answers 204
  and does nothing.
- `GET /api/v1/status`: `devices` is the number of the own devices. The other fields have no data of a user. The answer
  never has a name, the number of users or the devices of others.
- A new device above a limit gets 403. The message says if it is the limit of the user or of the relay.
- An app that gets 404 for `/api/v1/account` uses the paths of version 1 and only the filter on the phone.

## 8. App

### 8.1 Modules

- `core:alerts`: `AlertScope`, `RelayAccount` and the port `RelayAccountSource`. They are not in `core:health`, because
  `core:notify` and `feature:settings` need them and do not use that module.
- `core:notify`: `DeviceRegistration`, and the filter in `ProfileNotifications`. `PushInbox` handles the answer 409: it
  stores a new device ID and tries one more time.
- `data:relay`: the account and the path of version 2.
- `feature:settings`: the name of the user at the relay.
- `feature:notifications`: the matchers of a profile. It uses the same matcher editor of `core:ui` as the silences.
- `app`: `RelayTokensWithPush` leaves the relay with the old token before it saves a new one, and waits for at most 5
  seconds. The class `RelayExit` has this wait for the logout too.
- `core:device` depends on `core:alerts`, because the saved state of the notifications has the account and the matchers.

### 8.2 Profile

- The relay part of the profile shows the name that belongs to the token. For the shared token it says that all users of
  the relay have this token.
- The check of a new token reads the account. With an older relay it sends an empty history query instead.

### 8.3 Notification settings

- A profile has a list of matchers. Its text says that an alert must match all of them. A sheet changes the list and has
  a button to save it, unlike the other settings, because half of a matcher would hide alerts while the user types.
- If the operator set limits, the screen shows them below the list, without a way to change them.
- A change registers the device again. If the relay does not answer, the phone already applies the new list.

### 8.4 Errors

- 401: the app deletes the token and asks for a new one. The text says that the operator can have removed the user or
  made a new token.
- 403 for a device: the app shows the message of the relay and the limit of devices. `core:auth` gives 401 and 403 as
  the same error, so the app then asks for the `PushOffer`. Only a token that the relay accepts gets an answer.
- 429 and 5xx: the app keeps the token, shows _Relay not ready_ and tries again at the next sync.

## 9. Security

- A credential for Grafana never goes to the relay. `RelayHttp` knows no session, and `AuthenticatedHttp` refuses the
  host of the relay.
- The relay token is a `Secret` in the sealed storage. It goes only to the relay URL, over HTTPS and without a redirect.
- `SharedSecret` has the only comparison of a secret, and `SecretComparisonTest` checks this. The relay finds a token of
  a user by its hash.
- The app holds no push secret.
- The log can have the ID of a user. It never has a token, a hash, a name, a group, a matcher, an endpoint, a
  fingerprint or the text of a message.
- The database has names and groups. The rules of section 4.6 of the base specification for its file and its backup
  apply.

## 10. Tests and test stack

### 10.1 Unit tests

- `AlertScopeTest` of `core:alerts` has the rules of section 6.1. It proves with random scopes, matchers of all four
  operations and random labels that a device matcher never adds an alert.
- `UserScopeTest` has the groups and their file, `AlertFanOutTest` the messages for the devices of a user, and
  `HistoryRouteTest` and `HistoryLimitsTest` the history.
- `RelayDatabaseTest` proves that the update of an old database loses no device.
- `DeviceStoreTest` has the move of a device from `shared` to a user, and both limits.
- `UserCommandTest` has each command and each refusal of section 5.1.
- `RelayUsersTest` proves that a user cannot remove, count or see the devices of another one, that an old token gets
  401, that request 121 of one minute gets 429, and that the log has no name and no token.
- For the app, `RelayTokensWithPushTest` has the change of a token, `PushRegistrarTest` the answers 409 and 403, and
  `AlertNotifierTest` the scope of a message for more than 100 alerts.
- `RelayConnectionTest` proves that no request to the relay has a credential of the session, for each login method.

### 10.2 Test stack

The relay of the test stack has a shared token, which other tests use, and a groups file with the group `db` and the
matcher `team="db"`. The tests create their users with the command. `stackTest` proves:

- A user of the group `db` gets a push at ntfy for `team="db"` and none for another team. A device matcher for the other
  team does not change this.
- The history of this user has no alert of another team.
- After `user remove`, the next alert does not reach ntfy, and the token gets 401.
- The relay refuses the login of Grafana.

### 10.3 Virtual machine

The flake check `relay` proves the installation:

- The options of the module, the command `dragoneye-relay-user` and the examples of `docs/src/content/docs/relay.md`.
- The service starts without an access token file, and a user that the command creates can read the account.
- A database from before the users opens, and the status for the shared token has its device.
- The groups file limits the history of a user, and `user remove` gives 401 without a restart of the service.
- The journal has no token and no name of the test.

## 11. Not included

- OIDC at the relay (section 12).
- A web page or an HTTP interface for the operator.
- A list of the own devices with a way to remove one from another phone.
- More than one token for one user.

## 12. OIDC at the relay

The relay has no login with OIDC, because Authelia 4.39.28 does not support the flow below. A user of an OIDC profile
has a relay token like all others. This section has the facts for a later implementation.

The design:

- The app asks the provider for a second access token whose only audience is the relay URL (`resource` of RFC 8707). The
  token of Grafana never goes to the relay. Grafana 13.4.0 refused such a relay token with 401 in a test.
- The app takes the audience from the relay URL of the profile and not from an answer of the relay.
- The app authorizes with both resources and exchanges the code without `resource`. It then refreshes for Grafana first
  and for the relay second. With this order, the login of Grafana also survives at a provider that refuses the second
  refresh.
- The relay checks the JWT with `nimbus-jose-jwt` 10.11.1 and the key set of the provider. The check of the library
  accepts a token with two audiences, so the relay needs an own check for exactly one audience.

What the providers support:

- Authelia 4.39.28 narrows the refresh token to the first resource that a refresh names. One login thus cannot serve
  Grafana and the relay when Grafana gets the access token. It can when Grafana gets the ID token.
- The correction is in the OAuth library of Authelia from version 0.4.0. Authelia 4.39.28 does not have this version of
  the library, only its main branch does.
- Keycloak 26.8, Authentik 2026.11, Zitadel 4.23, Kanidm 1.12 and Dex 2.46 cannot do this flow. This comes from their
  source and documentation, not from a test. Their users keep the relay token.

What the relay already has for it:

- A user has a kind of login in the column `login`. The table has no constraint on its values, so a later kind needs no
  new table. A migration can add columns for the issuer and the subject with a unique index.
- Devices, limits and matchers belong to the user and not to the token.
- One function finds the user of a request, so a later check is a third step in section 3.2.
- A group is a name in the configuration, so a claim of the provider can later name the same groups.

Two questions have no answer yet: names of the provider are not unique, and a removed user must not come back with the
next token.
