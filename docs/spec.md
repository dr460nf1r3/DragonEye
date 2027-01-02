# DragonEye specification

This document describes the app, the relay, the watch app and the rules for the code. The files in [specs/](specs/README.md) describe single features in more detail. [specs/open-issues.md](specs/open-issues.md) has the known issues and what no test has proven, and [specs/later.md](specs/later.md) has what does not exist yet.

## 1. Purpose

DragonEye is an Android app that shows and operates a self-hosted Prometheus, Grafana and Alertmanager stack.

## 2. Scope

### In scope

- Grafana OSS dashboards, read-only, drawn with native panels.
- Alertmanager alerts and silences, read and write.
- Prometheus query console, targets and rules.
- Loki log screen ([Loki logs](specs/loki-logs.md)) with a live tail ([Live tail](specs/log-live-tail.md)).
- Login through an OpenID Connect provider, or with a Grafana user or a service account token (section 4.1).
- An assistant that analyses the data of the stack with a model of the user and suggests actions ([AI assistant](specs/ai-assistant.md)).
- Push notifications through Firebase Cloud Messaging (FCM) or UnifiedPush.
- A relay service that connects Alertmanager to the push services.
- An app, a tile and a complication for a watch with Wear OS, which get the alerts from the phone ([Wear OS tile and app](specs/wear-os.md)). Only the flavor `full` has the link to it.
- A Nix development shell and a local test stack.

### Out of scope

- Grafana Cloud.
- Dashboard editing.
- Grafana-managed alert rules. Alerts come from Alertmanager only.
- Screens of their own for Tempo and other data sources. A dashboard panel shows their results if the app supports its type ([Panel types](specs/panel-types.md)).
- iOS.

## 3. Decisions

| Topic               | Decision                                                                                                                        |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------- |
| Target              | Self-hosted Grafana OSS                                                                                                         |
| Dashboard rendering | Native Compose panels. No WebView.                                                                                              |
| Login               | Any OIDC provider, authorization code flow with PKCE, public client. A Grafana user or a service account token as alternatives. |
| Grafana API access  | JWT bearer token, accepted by Grafana `[auth.jwt]`, or the secret of the other login methods                                    |
| Prometheus access   | Through the Grafana data source proxy. The app has no direct access.                                                            |
| Alertmanager access | Through the Grafana data source proxy. The app has no direct access.                                                            |
| Push                | Relay service in this repository. FCM and UnifiedPush.                                                                          |
| Distribution        | APK files on GitHub releases, and an own F-Droid repository on GitHub Pages                                                     |
| Build flavors       | `full` (FCM and UnifiedPush) and `foss` (UnifiedPush only, no Google code, application ID with the suffix `.foss`)              |

## 4. Architecture

```
Android app ──OIDC──▶ OIDC provider (Authelia in the test stack)
     │
     ├──Bearer JWT──▶ Grafana ──▶ dashboards, queries      (/api)
     │                   ├─────▶ Prometheus    (/api/datasources/proxy/uid/<uid>/api/v1)
     │                   └─────▶ Alertmanager  (/api/datasources/proxy/uid/<uid>/api/v2)
     └──relay token─▶ Relay     (device registration, alert history)

Alertmanager ──webhook──▶ Relay ──▶ FCM ──────────▶ app (full)
                               └──▶ UnifiedPush ──▶ app (full, foss)
```

The app talks to Grafana and to the relay only. Grafana forwards the Prometheus and Alertmanager calls through its data source proxy.

### 4.1 Authentication

These steps are the login with OIDC. The other login methods are at the end of this section.

1. The user enters the issuer URL of the OIDC provider. The app reads `/.well-known/openid-configuration`.
2. The app opens a Custom Tab and does the authorization code flow with PKCE. The redirect uses the custom scheme `org.dr460nf1r3.dragoneye`. The profile chooses one of two redirect URIs, see the login methods below.
3. The provider can show a consent page. Authelia shows it at each new login. A token refresh needs no consent.
4. The app stores the refresh token encrypted with a key from the Android Keystore. A provider can rotate the refresh token at each use, as Authelia does, so the app saves the new token before it uses the new access token, and it never runs two refreshes at the same time.
5. The app calls `/api/user` of Grafana once before the session starts. Grafana 13.4 creates a new user at the first request and answers 401 to the requests that come at the same time. The app sends several requests after a login, so without this call it would renew the token, or end the session if the provider gave no refresh token. The answer does not stop the login.
6. The app sends the access token as `Authorization: Bearer` to Grafana. The only other place that gets it is the `userinfo_endpoint` of the provider, one time during the login, and only if this endpoint has the same scheme, host and port as the issuer or as the `token_endpoint` of the discovery document. If the endpoint is on a third server, the app does not call it and takes the user from the ID token. If the ID token has no `sub`, the login fails.
7. Grafana validates the token with `[auth.jwt]` and maps the `groups` claim to a Grafana role.
8. The relay has its own token for each user (section 4.6), and the app never sends a login of Grafana to it. It does not use forward-auth.

The app does not follow redirects on API calls. A reverse proxy with forward-auth answers a request that it does not accept with a redirect to the login page, and the app must read this as "not authenticated".

#### Server requirements

The test stack in `dev/stack/` is the reference configuration. `nix run .#stack-test` proves each point below.

- OIDC provider: a public client with PKCE and an access token that is a signed JWT with the audience that Grafana expects. For Authelia this means the scopes `openid offline_access profile email groups`, and `access_token_signed_response_alg: RS256`. A claims policy puts `preferred_username`, `email`, `name` and `groups` into the access token. The Grafana URL is in `audience`.
- Grafana: `[auth.jwt]` enabled, with the key set of the provider, `username_claim = preferred_username`, a `role_attribute_path` over `groups`, and `expect_claims` for `iss` and `aud`. Without the `aud` check, Grafana also accepts tokens that the provider issued for other clients.
- Grafana: a Prometheus data source and an Alertmanager data source. The profile holds their UIDs.
- The Grafana host must not be behind forward-auth, or the bearer token never reaches Grafana.

#### Roles

Grafana roles apply to all calls. A user with the Viewer role reads alerts and runs queries, but cannot create or expire a silence (HTTP 403). The app shows the write actions to each user and gives the reason when the server refuses one (section 6.2).

The smoke test of the test stack proves these facts for the roles Admin, Editor and Viewer on Grafana 13.4:

- All read endpoints of Prometheus and Alertmanager that the app uses answer through the data source proxy for each role.
- An Editor can create and expire a silence.
- The proxy refuses `POST /-/reload` for each role, so the app cannot reload the Prometheus configuration.
- Each role can read the full configuration (`/api/v1/status/config`, `/api/v2/status`). The server must not have secrets in these answers.
- Grafana does not set `createdBy` of a silence. The app sends the user name, but the field is not an audit trail.
- A Viewer can list the data sources, so the app can find the data source UIDs for each role.

#### Direct access

The app has no direct access to Prometheus and Alertmanager behind forward-auth. The test stack shows what it would need:

- A second Authelia client, because Authelia forbids `openid` on a client with the `authelia.bearer.authz` scope. This means a second login and a second token.
- A pushed authorization request and the `form_post` response mode. Authelia cannot post to a custom scheme, so the app needs an HTTP listener on `127.0.0.1` for the redirect.
- The `resource` parameter in the request. A token with `audience` only is refused on API paths.
- Authelia access rules for roles. Without them, each user who can log in can create and delete silences and reload Prometheus.

The test stack keeps this client (`dragoneye-api`) and its checks, so the option stays proven.

#### Login methods

A profile has one of three login methods. OIDC is the recommended one.

The OIDC login follows the standards (OIDC Core, PKCE, RFC 8414 discovery) and is not tied to one provider. Authelia is the reference implementation: it is the only provider in the test stack, and unit tests cover the variations that Authelia does not show. A profile can set the scopes, more parameters of the authorization request, and whether Grafana gets the access token or the ID token.

A profile also chooses one of two redirect URIs:

- `org.dr460nf1r3.dragoneye:/oauth2redirect` is the default. It has the form of RFC 8252 section 7.1, where a custom scheme has no authority.
- `org.dr460nf1r3.dragoneye://oauth2redirect` is for a provider that does not accept the first one, such as GitLab.

The user chooses between two fixed values and cannot enter another one, because the manifest of the app must have the scheme. The app does not try the second one by itself, because a provider shows a wrong redirect URI only as a page in the browser. The app accepts a redirect only at the address that the pending login used. A profile without a stored choice uses the default.

| Method                | The app stores                 | Request to Grafana              | A later 401                     |
| --------------------- | ------------------------------ | ------------------------------- | ------------------------------- |
| OIDC                  | Access token and refresh token | `Authorization: Bearer` (JWT)   | One refresh, then a new request |
| User and password     | User name and password         | `Authorization: Basic`          | The session ends                |
| Service account token | The token                      | `Authorization: Bearer` (token) | The session ends                |

- The app verifies a password or a token with a call to Grafana before it stores it.
- All three are stored only in the encrypted file of `core:auth`. A password or token is never part of the profile, a log or an error message.
- A password acts with the role of its user. A service account token has a fixed role, and an action such as a silence has the name of the service account, not of a person.
- Sign-out deletes the stored secret. The app cannot revoke a password or a service account token on the server.

### 4.2 Instance profiles

A profile holds one stack:

- name
- login method. For OIDC it has the issuer URL, the client ID, the scopes, more parameters of the authorization request, the token that Grafana gets and the redirect URI.
- Grafana URL
- UID of the Prometheus data source. The app proposes the default Prometheus data source.
- UID of the Alertmanager data source (optional)
- UID of the Loki data source (optional). The app proposes the default one, also for a profile of an older version. The profile keeps the choice to have none, so the app does not propose one again.
- Relay URL (optional). The token of the relay is in the encrypted storage and not in the profile.
- if certificate authorities that the user installed are trusted (section 10)
- the length of an acknowledgement and the number of alerts that needs a confirmation (section 6.2). They belong to a profile, because a production stack needs other values than a stack at home.
- the servers of news feeds that the user permitted

The app supports more than one profile. The way to a feature is always there, also when its data source or URL is empty. The screen of the feature then says what the profile does not have and where to set it. A button that is not there explains nothing, and a user cannot find out from it that the feature exists. A part of a screen, such as the earlier occurrences of an alert, follows the same rule: it has the button that leads to the explanation.

### 4.3 Android modules

| Module                    | Type    | Content                                                                                                                                                                                          |
| ------------------------- | ------- | ------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------------ |
| `app`                     | Android | Navigation, theme, dependency wiring, flavors                                                                                                                                                    |
| `core:model`              | JVM     | Profile, time range, errors, the age of a value, the owner of the data of a profile, the ports for settings, the unlock, the files for other apps and the log                                    |
| `core:assistant`          | JVM     | The chat with a model, its engine and tools, the suggestions, the prompt, the ports for the model server and the storage                                                                         |
| `core:auth`               | JVM     | The three login methods, tokens, authenticated HTTP clients and WebSockets, hosts of the local network, parser threads, name of the user, owner of a screen, ports that `core:device` implements |
| `core:backup`             | JVM     | The format and the encryption of a backup, the order of a restore, the contracts for what a store has in it                                                                                      |
| `core:device`             | Android | Keystore, encrypted files, files for other apps, profiles, kept data, kept choices, settings, certificate trust, permission for the local network, unlock, appearance, Android log               |
| `core:dashboard`          | JVM     | Dashboard model, template variables, links, execution of the panel queries                                                                                                                       |
| `core:alerts`             | JVM     | Alerts, groups, silences and their templates, label matchers, the acknowledgement, the alert history and its wire format                                                                         |
| `core:query`              | JVM     | The completion for PromQL and LogQL, the query console, history and saved queries, targets, rules, links to the console                                                                          |
| `core:queryview`          | Android | The parts that the query console and the log screen share: query field, run button, period, saving, the notes about an old result, the cards that link them                                      |
| `core:variableview`       | Android | The button and the sheet of the variables, for the dashboard screen and the setup of a widget                                                                                                    |
| `core:lezer`              | JVM     | The runtime of Lezer, which reads the parser tables of a query language. PromQL and LogQL use it                                                                                                 |
| `core:logs`               | JVM     | The contract for the logs of Loki, a line with its level and its fields, the paging, the run of a query, the lines around a line, the LogQL grammar, the builder, the selector for an alert      |
| `core:logview`            | Android | The row and the detail of a log line, for the log screen and the logs panel                                                                                                                      |
| `core:health`             | JVM     | State of the four services, the wire format of the status of the relay                                                                                                                           |
| `core:notify`             | JVM     | Rules, content and actions of the notifications, polling, registration, the wire format of the push                                                                                              |
| `core:kept`               | JVM     | The last value of a server with its time: the rule for its age, the contracts of the storage and of the choices of the user, the feed of a screen and the writer                                 |
| `core:surface`            | JVM     | What the widgets, the tile and the shortcuts show, when a value is old, what the app lock hides                                                                                                  |
| `core:transform`          | JVM     | The transformations of a panel, which run in the app after the answer of Grafana                                                                                                                 |
| `core:update`             | JVM     | Versions, the rules of the update check, the text rules of a changelog, the ports for the settings, the source and the display                                                                   |
| `core:chart`              | Android | Scales, axes, gestures and the drawing of all panels, a table as CSV, the time range picker                                                                                                      |
| `core:diagram`            | Android | The plane with its gestures, and the drawing of the node graph, the map, the canvas, the flame graph and the trace                                                                               |
| `core:ui`                 | Android | Theme, common components, navigation interface, the words for a `StackError`, sharing with another app and the image for it                                                                      |
| `core:look`               | Android | What the app of the phone and the app of the watch both show, without a Material library: the launcher icon, the backup rules, the colour, shape, icon and word of a severity                    |
| `core:wear`               | JVM     | What the phone and the watch send to each other, the rules of the phone for a request of the watch, and the ports of both sides                                                                  |
| `data:assistant`          | JVM     | The formats of Anthropic and OpenAI, their streams, the check of a connection, without `core:auth`                                                                                               |
| `data:grafana`            | JVM     | Grafana API client, dashboard JSON model                                                                                                                                                         |
| `data:github`             | JVM     | The newest release on GitHub, without `core:auth` and thus without a credential                                                                                                                  |
| `data:prometheus`         | JVM     | Prometheus HTTP API client                                                                                                                                                                       |
| `data:loki`               | JVM     | Loki HTTP API client                                                                                                                                                                             |
| `data:alertmanager`       | JVM     | Alertmanager v2 API client                                                                                                                                                                       |
| `data:relay`              | JVM     | Client of the relay: history, devices, status                                                                                                                                                    |
| `data:health`             | JVM     | Status of Grafana, and the state of all services                                                                                                                                                 |
| `data:news`               | JVM     | Client of the feeds of the news panel, without the login                                                                                                                                         |
| `feature:dashboards`      | Android | Dashboard list, dashboard screen, panels                                                                                                                                                         |
| `feature:alerts`          | Android | Alert list, alert detail, the actions on an alert                                                                                                                                                |
| `feature:silences`        | Android | Silence list, silence form, silence templates                                                                                                                                                    |
| `feature:history`         | Android | Timeline of fired and resolved alerts                                                                                                                                                            |
| `feature:query`           | Android | Query console, history and saved queries, targets, rules                                                                                                                                         |
| `feature:logs`            | Android | The log screen with the selector editor and the live tail, the lines around a line                                                                                                               |
| `feature:health`          | Android | Stack health                                                                                                                                                                                     |
| `feature:settings`        | Android | Profiles, login, app lock, the onboarding, the updates, backup and restore                                                                                                                       |
| `feature:notifications`   | Android | Notification settings of a profile, quiet hours, severity rules                                                                                                                                  |
| `feature:assistant`       | Android | The chat, the setup and the settings of the assistant, the editor of the prompt                                                                                                                  |
| `offline`                 | Android | The work that refreshes the starred dashboards, the alerts and the silences while the app is closed                                                                                              |
| `push:notifications`      | Android | Notification channels, the notifications and their actions                                                                                                                                       |
| `push:work`               | Android | The work that refreshes after a push, polls without a relay and repeats the registration                                                                                                         |
| `push:unifiedpush`        | Android | UnifiedPush, for both flavors                                                                                                                                                                    |
| `push:fcm`                | Android | Firebase Cloud Messaging, only for the flavor `full`                                                                                                                                             |
| `surface`                 | Android | App widgets with their setup, Quick Settings tile, app shortcuts, the work that refreshes their values                                                                                           |
| `update`                  | Android | The work that checks once a day, the notification about a new version and its channel                                                                                                            |
| `wear:phone`              | Android | The phone side of the Wearable Data Layer, only for the flavor `full`                                                                                                                            |
| `wear:watch`              | Android | The watch side of the Wearable Data Layer                                                                                                                                                        |
| `wear:app`                | Android | The application of the watch, with the application ID and the version of `app`                                                                                                                   |
| `wear:tile`               | Android | The tile and complication                                                                                                                                                                        |
| `testing:baselineprofile` | Android | The recording of the baseline profile on a device                                                                                                                                                |
| `testing:fakes`           | JVM     | A fake for each contract of a JVM module                                                                                                                                                         |
| `testing:screens`         | Android | Window sizes and languages, the comparison with a reference image, the check of the touch targets, the haptics that a screen caused, the wait for a condition                                    |
| `testing:stack`           | JVM     | Scripted login, HTTP client and test alerts for the tests against the test stack                                                                                                                 |
| `lint-rules`              | JVM     | The custom detekt rules of section 8.3                                                                                                                                                           |
| `architecture-tests`      | JVM     | The Konsist tests of section 8.4                                                                                                                                                                 |
| `relay`                   | JVM     | Relay service (section 4.6)                                                                                                                                                                      |

The modules may only have these dependencies on each other. An architecture test reads this graph, so a new dependency needs a change here first. An edge that nobody uses fails too. A module without an edge has an empty right side:

```
app                ──▶ feature:dashboards, feature:settings, feature:alerts, feature:silences, feature:history,
                       feature:query, feature:logs, feature:health, feature:notifications, feature:assistant,
                       offline, surface, update, push:notifications, push:work, push:unifiedpush, push:fcm, wear:phone,
                       data:assistant, data:grafana, data:github, data:prometheus, data:loki, data:news, data:alertmanager,
                       data:relay, data:health,
                       core:alerts, core:assistant, core:auth, core:backup, core:dashboard, core:device, core:health, core:logs,
                       core:notify,
                       core:query, core:queryview, core:surface, core:transform, core:update, core:wear, core:kept,
                       core:look, core:ui, core:model
feature:dashboards ──▶ core:dashboard, core:chart, core:diagram, core:variableview, core:auth, core:logs, core:kept,
                       core:look, core:ui, core:model
feature:settings   ──▶ core:alerts, core:backup, core:dashboard, core:auth, core:surface, core:update, core:kept,
                       core:look, core:ui, core:model
feature:alerts     ──▶ core:alerts, core:auth, core:kept, core:look, core:ui, core:model
feature:silences   ──▶ core:alerts, core:auth, core:kept, core:look, core:ui, core:model
feature:history    ──▶ core:alerts, core:kept, core:look, core:ui, core:model
feature:query      ──▶ core:query, core:alerts, core:chart, core:dashboard, core:queryview, core:kept, core:look,
                       core:ui, core:model
feature:logs       ──▶ core:logs, core:logview, core:query, core:queryview, core:alerts, core:dashboard, core:look,
                       core:ui, core:model
feature:health     ──▶ core:health, core:alerts, core:kept, core:look, core:ui, core:model
feature:notifications ──▶ core:notify, core:surface, core:alerts, core:look, core:ui, core:model
feature:assistant  ──▶ core:assistant, core:alerts, core:auth, core:dashboard, core:look, core:notify, core:query,
                       core:ui, core:model
surface            ──▶ core:surface, core:alerts, core:chart, core:dashboard, core:variableview, core:look, core:ui,
                       core:model
offline            ──▶ core:alerts, core:auth, core:dashboard, core:kept, core:model
update             ──▶ core:update, core:ui
push:notifications ──▶ core:notify, core:alerts, core:look, core:ui, core:model
push:work          ──▶ core:notify, core:alerts, core:model
push:unifiedpush   ──▶ core:notify, core:model
push:fcm           ──▶ core:notify, core:model
wear:app           ──▶ core:alerts, core:look, core:model, core:notify, core:wear, wear:tile, wear:watch
wear:phone         ──▶ core:surface, core:wear, core:alerts, core:model
wear:watch         ──▶ core:wear
wear:tile          ──▶ core:look, core:wear, core:alerts, core:model
core:chart         ──▶ core:dashboard, core:model, core:look, core:ui, core:logs, core:logview, core:transform
core:diagram       ──▶ core:dashboard, core:model, core:chart, core:look, core:ui
core:ui            ──▶ core:alerts, core:kept, core:look, core:model, core:update
core:look          ──▶ core:alerts
core:queryview     ──▶ core:query, core:chart, core:dashboard, core:look, core:ui, core:model
core:logview       ──▶ core:logs, core:look, core:ui, core:model
core:variableview  ──▶ core:dashboard, core:look, core:ui, core:model
core:device        ──▶ core:alerts, core:assistant, core:auth, core:backup, core:dashboard, core:logs, core:notify, core:query, core:surface,
                       core:update, core:kept, core:model
data:assistant     ──▶ core:assistant, core:model
data:grafana       ──▶ core:auth, core:dashboard, core:model
data:github        ──▶ core:update
data:prometheus    ──▶ core:auth, core:dashboard, core:health, core:query, core:model
data:loki          ──▶ core:alerts, core:auth, core:dashboard, core:logs, core:query, core:model
data:alertmanager  ──▶ core:alerts, core:auth, core:kept, core:model
data:relay         ──▶ core:alerts, core:auth, core:health, core:notify, core:model
data:health        ──▶ core:alerts, core:auth, core:health, core:model
data:news          ──▶ core:dashboard, core:model
core:surface       ──▶ core:alerts, core:dashboard, core:model
core:update        ──▶ core:model
core:query         ──▶ core:alerts, core:dashboard, core:lezer, core:logs, core:model
core:health        ──▶ core:alerts, core:model
core:wear          ──▶ core:alerts, core:notify, core:model
core:notify        ──▶ core:alerts, core:model
core:kept          ──▶ core:model
core:alerts        ──▶ core:kept, core:model
core:lezer
core:logs          ──▶ core:alerts, core:lezer, core:model
core:assistant     ──▶ core:alerts, core:dashboard, core:health, core:logs, core:notify, core:query, core:model
core:auth          ──▶ core:backup, core:model
core:backup        ──▶ core:model
core:dashboard     ──▶ core:kept, core:logs, core:model
core:transform     ──▶ core:dashboard, core:model
relay              ──▶ core:alerts, core:health, core:notify, core:model
```

- A contract is an interface in a JVM module, and the implementation can be in another module. The screens thus use `ProfileStore` and `AppLockSettings` from `core:model`, and only `app` depends on `core:device`.
- A line without an arrow is a module that needs no other one.
- `core:assistant` has no client of its own for the stack. Its tools read through the contracts of the screens with the login of the user, and only `SuggestedActions` writes. A tool cannot call it, because the tap of the user is the only way to it ([specs/ai-assistant.md](specs/ai-assistant.md)).
- `core:lezer` is not a part of `core:query`, so that `core:logs` does not depend on the query console. It has no grammar. The tables and the words of a language are in the module that uses them.
- `core:queryview` exists for the same reason: `feature:query` and `feature:logs` share the parts around a query. It has no grammar and no completion.
- `core:logview` is a module of its own, because `feature:logs` and `core:chart` both show the row and the detail of a log line. In `core:ui`, each feature module and `push:notifications` would get `core:logs` with the LogQL parser.
- `core:variableview` is a module of its own for the same reason. `feature:dashboards` and `surface` both show the variables, and a feature module cannot depend on another one.
- `core:dashboard` depends on `core:logs`, because it reads the log lines out of the answer for a panel. This has no Android, so a test against the test stack proves it.
- `core:auth`, `core:dashboard`, `core:alerts` and the `data` modules are JVM modules, so their tests can run against the test stack without an emulator.
- An `ApiRequest` can have headers, but not the ones that `core:auth` or OkHttp sets, for example `Authorization`, `Cookie` or `Host`. `proxyPath` of `core:auth` gives the address of an API behind the data source proxy of Grafana, and each `data` module uses it.
- Tokens never leave `core:auth`, with one exception: the two parts of the logins in a backup, which `core:backup` writes to the file that the user asked for ([specs/backup.md](specs/backup.md)). `core:auth` opens an encrypted file through the port `SealedStorage`, and `core:device` implements this port without knowledge of the content.
- `data:assistant` does not use `core:auth`, so no login of the stack can reach the server of a model. It has an HTTP client of its own. The port `ModelTrust` of `core:assistant` gives it the certificate authorities that the user installed, and `core:device` implements the port with the same class as `TransportTrust`.
- The key of a model is an `ApiKey`, whose text form hides it. Only `core:assistant`, `data:assistant`, `core:device` and `feature:assistant` can name this type. The key leaves the phone in the request to its own server and in a backup.
- `core:health` is not a part of `core:query`, because the relay uses its wire format and does not need the PromQL parser. `core:query` and `core:health` have no Hilt, and the `data` modules provide their classes.
- `data:health` puts the state of the services together. It gets the parts of Prometheus, Alertmanager and the relay through ports, because no `data` module depends on another one.
- An address from a server never opens after one tap, because each user who can edit there can write it. A screen gives it as a `ServerAddress` to `addressOpener()` of `core:ui`, and only `AddressHost` around the screens can open it, after a confirmation. An architecture test refuses each other way. The host also takes the links that Compose opens itself. A sheet above the screens puts its content into `OpenedInApp`, so it closes when the app shows the address itself, and stays behind the question for a browser. The app opens the page under the ASCII name of its server, so a browser cannot read the name in another way than the app. A dashboard of the active Grafana opens in the app through the package `link`.
- The release page of this project is a `ReleasePage` and opens without a question. The app makes its address itself, from a constant and a checked `ReleaseVersion`, so the user would have nothing to check, and a question without a reason teaches a user to confirm each one. The type takes a version and no text, so no address from an answer can get in. A new fixed page needs its own type in the same way.
- `core:ui` has the behaviour that all screens share. `ProfileFeed` loads the content of the active profile again and keeps the last content while it loads or if this fails. `TimeText` writes each time and age, and its caller says if the age starts the text or is inside a sentence, which matters for the capital in German, and `deviceZone()` gives a time zone that follows the setting of the phone.
- `AuthenticatedStream` of `core:auth` opens a WebSocket with the login of the user, and `AuthenticatedHttp` sends a request. Both renew a refused token one time with the same code. Grafana checks the token only when a WebSocket opens, so `core:auth` closes the connection itself when the user signs out or another one signs in ([Live tail](specs/log-live-tail.md)).
- `Transport` of `core:auth` refuses an answer of more than 16 MB with `StackError.AnswerTooLarge`. It counts the bytes after gzip while they arrive, and it does not read the rest. The parsed answer needs some times this size, and Android gives an app 256 MB on many phones, so a larger answer could end the app. A write with such an answer is `AnswerLost`.
- A `data` module reads each answer that grows with the stack on the `ParserThreads` of `core:auth`. A view model calls from the main thread, and an answer with megabytes would stop the screen.
- `core:alerts` depends on neither `core:auth` nor Hilt, because the relay uses it too. The app and the relay share the types of the history and the rules of the label matchers, so there is no separate module for the wire format, and the app does not depend on Ktor. A test compares the JSON of these types with a fixed text.
- `core:notify` has the decisions of the push and the notifications without Android and without Hilt, because the relay uses its wire format. The four `push` modules implement its ports, and `app` creates the classes that need more than one of them.
- `app` also adds the push to two contracts of `core:auth`. Its `Sessions` leaves the relay before a sign-out and deletes the data of the profile (section 4.7), and its `RelayTokens` registers the phone after a new token. No screen thus has to know about the push.
- `ShownNotifications` of `core:notify` removes the notifications of a profile together with the state that names them, and it drops an answer that arrives after that. The stores with a state for each profile refuse a change for a profile that does not exist, so a registration that ends late leaves nothing on the phone.
- The push services are modules and not source sets of a flavor. A module for FCM can be absent from the flavor `foss` as a whole, and `app` depends on it with `fullImplementation`. An architecture test and a Gradle check prove it (section 8.4).
- The widgets, the tile and the shortcuts are one module, because they share the links, the texts, the icons and the refresh. `surface` only draws and publishes. The decisions are in `core:surface`, which has no Android.
- `surface` never reads from Grafana to draw. `core:alerts` and `core:dashboard` tell their observers each answer, so the alert list, the polling and the push also refresh the widgets. The work of `surface` runs each 15 minutes while a widget or the tile exists, and leaves out a count that is less than 10 minutes old.
- `offline` only reads. `core:alerts` and `core:dashboard` give its answers to their observers, which save them, so a run and an open screen keep the same entries. It has no part in the push or the widgets, so `surface` does not start it.
- `data:github` does not depend on `core:auth`, so no credential can reach GitHub. Only this module knows the host `api.github.com`, and an architecture test checks it.
- `app` binds the `SetupGate` of `surface`, which puts the setup of a widget behind the app lock.
- `app` binds `NotificationLinks` of `push:notifications` and `SurfaceLinks` of `surface` to one class. The package `link` writes and reads the intent of each link, so a notification, a widget, the tile and a shortcut open the app in the same way. The intents of the static shortcuts are in `app/src/main/app_shortcuts.xml`, because Android reads them without the app. A Gradle task writes the application ID of the flavor into them.
- `app` is in the share sheet of Android for a text. `sharedLinkIn` of `core:dashboard` finds the link in it and the profiles that have its server, and it only compares texts. The package `link` opens the dashboard, asks for the profile or shows a message (section 6.1).
- The application configures WorkManager, and WorkManager starts at its first use. The push, `surface`, `offline` and `update` use this one. The manifest of `app` removes `WorkManagerInitializer`, and no other initializer can depend on it, because WorkManager would then start two times and throw an exception.
- The alerts, the silences and the history are three feature modules, because they have no code in common apart from `core:alerts` and `core:ui`. A screen opens a screen of another module through a callback that `app` connects.
- `wear:app` is an application of its own and has no flavor. It does not use `core:ui`, because Compose for Wear OS has its own Material library and one APK must not have both. What the two applications share is in `core:look`. [specs/wear-os.md](specs/wear-os.md) has the reasons for the modules of the watch.
- `testing:fakes`, `testing:screens` and `testing:stack` are only permitted in tests. `testing:baselineprofile` is a test application of its own, which installs `app` and operates it. The suites `stackTest` of `core:dashboard`, `core:alerts`, `core:logs` and `core:notify` also use `core:auth`, `core:transform` and the `data` modules, because they wire the real classes of the app. The suite of `core:dashboard` also uses `core:assistant`, because the tools of the assistant need the dashboard engine.

### 4.4 Technology

- Kotlin, Jetpack Compose, Compose Material 3 1.5 or later (Material 3 Expressive).
- Latest stable versions of Kotlin, the Android Gradle Plugin and the Jetpack libraries. `targetSdk` 37 and `compileSdk` 37.2. Compose UI needs `compileSdk` 37.1 or later.
- Kotlin coroutines and Flow. OkHttp with kotlinx.serialization. The app has no multiplatform target, so Ktor gives no benefit in the app.
- Login: `androidx.browser` for the browser step and OkHttp for the token calls. AppAuth-Android has had no release since December 2021.
- Navigation 3. DataStore for settings. The app has no database, because the kept data is in encrypted files.
- Dependency injection: Hilt.
- Minimum SDK 36 (Android 16). Material 3 Expressive is the platform design language from this version.
- Charts: one module, `core:chart`, draws all panels on the Compose `Canvas`. It has no chart library. The panel types (time series, stat, gauge, bar gauge, state timeline) share one scale, axis and gesture model, and a library covers only the time series type. The charts use the theme colour roles and the motion scheme. The drawing logic (scales, ticks, downsampling, hit tests) is plain Kotlin with unit tests.
- Relay: Kotlin with Ktor on the JVM, so the repository has one toolchain. Section 4.6 has the libraries and the reasons.
- Label matchers: RE2/J. Alertmanager uses RE2, so the app and the relay understand the same regular expressions, and a pattern from a user cannot block a thread.

#### Versions

`gradle/libs.versions.toml` has the versions of all libraries and plugins. These combinations need a correction in the build:

- Hilt brings a version of `kotlin-metadata-jvm` that cannot read the metadata of Kotlin 2.5.0, and its processor then fails. `HiltConvention.kt` in `build-logic` has a constraint for the `ksp` configuration that takes the version of Kotlin instead.
- The UnifiedPush connector brings `com.google.crypto.tink:tink`, and the app has `tink-android` with the same classes. The build then fails with `Duplicate class com.google.crypto.tink`. `push:unifiedpush` thus excludes `tink` and adds `tink-android` as `runtimeOnly`.
- Roborazzi brings Espresso 3.5.1, which calls a method that Android 17 removed. The image of a view then fails with `NoSuchMethodException: android.hardware.input.InputManager.getInstance()`. A module without the test library of Compose needs a constraint on a newer Espresso, as `wear:tile` has it.
- Konsist contains a Kotlin compiler of its own, which can be older than the one of the project. If the architecture tests cannot parse a file, it can have syntax that is too new for this compiler.

#### Material 3 Expressive

Experimental and alpha Expressive APIs are permitted. A component is not avoided because it is not stable.

- The opt-in for `@ExperimentalMaterial3ExpressiveApi` and `@ExperimentalMaterial3Api` is a compiler argument for all UI modules. No `@OptIn` annotation is necessary at each use.
- If a component exists only in an alpha version of Compose Material 3, the project can use that alpha version. The version is pinned, and an update is a separate commit with its screenshot tests.
- An experimental API can change. The screenshot tests of section 9 show a change in behaviour after an update.

### 4.5 Code conventions

- A ViewModel owns the screen state and exposes it as `StateFlow`. Screen composables are stateless and receive state and callbacks.
- Screen state is a sealed interface (loading, content, error). `when` over it is exhaustive.
- Composables collect state with `collectAsStateWithLifecycle`.
- Coroutines start in `viewModelScope`. `GlobalScope` is not permitted.
- Data layer functions return a sealed type with a typed error, for example `Outcome` of `core:model`. They do not return `kotlin.Result`, whose error has no type, and they do not throw across module borders.
- Models are immutable data classes.
- `!!` is not permitted outside tests.

Checks of section 8 enforce a part of these conventions:

- A class has no public `MutableStateFlow` or `MutableSharedFlow` (section 8.4). Nothing checks that a screen composable is stateless.
- `collectAsState`, `GlobalScope` and `runBlocking` are forbidden calls (section 8.3), and `!!` is a finding.
- A public function of `core` and `data` has no `@Throws` and returns no `kotlin.Result` (section 8.4). A test cannot see an exception that a function throws and does not declare.
- The compiler demands an exhaustive `when` over a sealed type. The three states of a screen and the immutable models are a matter of the review.

### 4.6 Relay

The relay is one JVM process with one SQLite file. It receives the webhook of Alertmanager and answers questions about the alert history. It also sends the push messages. A user who does not need the history or push does not have to run it.

#### Configuration

The relay reads environment variables. Its only configuration file has the groups of the users. If a value is missing or wrong, it does not start and names the variable.

| Variable                                   | Default     | Content                                                                                |
| ------------------------------------------ | ----------- | -------------------------------------------------------------------------------------- |
| `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE`      | required    | File with the secret of the webhook, 32 characters or more                             |
| `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`        | not set     | File with the shared token of an older installation, 32 characters or more             |
| `DRAGONEYE_RELAY_GROUPS_FILE`              | not set     | JSON object with the matchers of each group                                            |
| `DRAGONEYE_RELAY_DATABASE`                 | required    | Path of the SQLite file                                                                |
| `DRAGONEYE_RELAY_HOST`                     | `127.0.0.1` | Address to listen on                                                                   |
| `DRAGONEYE_RELAY_PORT`                     | `9095`      | Port to listen on                                                                      |
| `DRAGONEYE_RELAY_RETENTION_DAYS`           | `30`        | Days until an entry is deleted, from 1 to 36500                                        |
| `DRAGONEYE_RELAY_ALERTMANAGER_URL`         | not set     | Alertmanager without a login, for the comparison of the open entries                   |
| `DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE` | not set     | File with the key of the FCM service account, with the rules of the other secret files |
| `DRAGONEYE_RELAY_FCM_APP_FILE`             | not set     | The `google-services.json` of the same Firebase project                                |
| `DRAGONEYE_RELAY_MAX_DEVICES`              | `100`       | Devices of all users, from 1 to 1000                                                   |
| `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`     | `10`        | Devices of one user, from 1 to 1000                                                    |

The relay speaks HTTP. TLS is the task of the reverse proxy that also stands in front of Grafana.

#### API

| Request                             | Login          | Purpose                                                                                   |
| ----------------------------------- | -------------- | ----------------------------------------------------------------------------------------- |
| `GET /api/v1/health`                | none           | 200 if the relay runs                                                                     |
| `POST /api/v1/webhook/alertmanager` | webhook secret | Receives the webhook of Alertmanager, version 4. Answers 204.                             |
| `POST /api/v1/history/query`        | access token   | Answers a `HistoryQuery` with a `HistoryPage`, the newest start first                     |
| `GET /api/v1/push`                  | access token   | Gives the `PushOffer`: the public key of the relay and the FCM project                    |
| `GET /api/v1/account`               | access token   | Answers the `RelayAccount` of the user: name, devices, limit of devices and `AlertScope`  |
| `PUT /api/v2/devices/{id}`          | access token   | Registers or replaces a `DeviceRegistration`: endpoint and matchers. Answers 204.         |
| `PUT /api/v1/devices/{id}`          | access token   | The same with only the `PushEndpoint`, for older apps                                     |
| `DELETE /api/v1/devices/{id}`       | access token   | Removes a device. Answers 204, also for one that it does not know.                        |
| `GET /api/v1/status`                | access token   | Answers a `RelayStatus`: version, `startedAt`, `lastWebhookAt`, `devices`, `failingTasks` |

- An error has the JSON body `{"message": "..."}`, as in Grafana. The relay answers 400 for a body that it cannot read, 401 for a wrong secret or token and 413 for a webhook of more than 5 MiB or another body of more than 64 KiB. It checks the login before it reads the body. Alertmanager repeats a webhook after a 5xx answer and does not repeat it after a 4xx answer.
- The query is a `POST` with JSON, so the labels are not in the URL and not in the access log of a proxy. The matchers have the same type as in a silence.
- A page has 100 entries by default and 500 at most. `next` is the value for `before` in the next request, and it is null on the last page. The position is an entry and not a number of entries, so a new alert does not move the pages.
- A query has at most 50 matchers, and the relay answers 400 for more, and also for a matcher that is not valid or too long, because an empty answer would say that there was no alert. The limits are the ones of section 6.2 in [Relay for more than one user](specs/relay-users.md). The filter of the app has one for each label that the user touches. A query ends when the client closes the connection, and after 20 seconds with 503, because the app waits for 30 seconds.
- The relay answers 403 for a new device above the limit of the user or of the relay. A known device can always change its endpoint. It answers 409 for the ID of a device of another user, and the app then makes a new ID.
- A user can send 120 requests per minute and two history queries at the same time. The relay then answers 429 with `Retry-After`.
- The app and the relay have separate releases, so a change to these types must stay compatible: a new field needs a default. An incompatible change gets the path `/api/v2`.

#### Logins

- **Webhook**: Alertmanager sends the secret as `Authorization: Bearer`, from `http_config.authorization.credentials_file`.
- **App**: each user of the relay has an own token, which the operator makes with `dragoneye-relay user add`. The user enters it in the profile, and the app sends it as `Authorization: Bearer`. The relay stores only its SHA-256 hash. [Relay for more than one user](specs/relay-users.md) has the users, their limits, the filter and the commands.
- **Shared token**: an installation from before the users can keep its access token file. Its devices belong to the user `shared`.

The operator generates the webhook secret and the shared token, for example with `openssl rand -hex 32`. The relay reads them only from files and compares them in constant time, which an architecture test checks in the source. It does not start if a value is too short, if both are the same or if each user of the machine can read or write the file. It does not log them, and it writes a line without the header and the body for each request that it refuses. `dragoneye-relay user token` replaces the token of a user without a restart and also removes the devices of the user.

The relay does not accept a login of Grafana. The app would have to send a password or a token of Grafana to a second host for this, and a wrong or hostile relay URL could collect it. Login with OIDC at the relay does not exist. [Relay for more than one user](specs/relay-users.md) has the reason.

In the app, `core:auth` has two contracts for the relay:

- `RelayTokens` saves the token in the encrypted storage. A token belongs to the relay URL that the profile has at this time, so another URL does not get it. A logout deletes the token with the session.
- `RelayHttp` sends a request only to the relay URL, only with this token, only over HTTPS and without following a redirect. A token that is missing or refused is a missing permission and not a logout, because a new login to Grafana does not help.

Grafana and the relay need different hosts or ports. If the two addresses are the same, `RelayHttp` and `AuthenticatedHttp` both refuse the request, and the login refuses it too.

#### Storage

- SQLite through JDBC, without a mapping library, because there are four small tables. A self-hoster has one file for the backup. The regular expressions run in Kotlin with the rules of `core:alerts`.
- An entry is one occurrence of an alert: its fingerprint and the time of its start. Alertmanager repeats a notification and can send it twice, and both only change the entry.
- A resolved alert that fires again soon keeps its start in Alertmanager. The entry is then open again.
- Each hour the relay deletes the entries that ended before the retention time. An open entry is deleted if no notification came during this time. The `repeat_interval` of Alertmanager must therefore be shorter than the retention time.

Alertmanager sends no notification for a silenced alert, so the relay does not see an alert that starts and ends during a silence. If an alert ends during a silence, Alertmanager 0.35.1 does not send the end after the silence either, and the entry stays open. An acknowledgement is a silence, so this is a normal case.

If `DRAGONEYE_RELAY_ALERTMANAGER_URL` is set, the relay thus reads `/api/v2/alerts` every 15 seconds and makes its open entries equal to this list. An alert in the list gets an entry, also when it is silenced. An open entry that is not in the list ends at the time of the request, so the end is up to 15 seconds late if there is no notification.

- An entry with a notification that is newer than the request does not change.
- After a restart Alertmanager has no alerts until Prometheus sends them again. The relay ends their entries and opens them again when the alerts are back.
- If the request fails, the history does not change. The relay writes one line to the log at the first failure and one when it works again.
- The relay sends no login to Alertmanager and does not follow redirects. It is recommended to run both on the same machine or in a private network.

- The database stores the number of its last migration in `user_version`. A relay does not open the database of a newer relay. A migration never changes, and a new one is added after it.
- The relay creates the file for its owner only and takes the access from other users of the machine when it opens an old file. The endpoints and the signing key in the file are enough to wake each phone.
- The writes of the history, its queries and the devices have one connection each, so a slow query stops neither the webhook nor a registration.
- Each hour the relay also deletes the devices that did not register for 30 days. The app registers once a day.
- An error of the comparison or of the cleanup, for example of a full disk, does not end it. The status names the task in `failingTasks` until a run succeeds. `GET /api/v1/health` has no login and does not show it.

#### Push

The relay sends the alerts of each accepted webhook to the devices whose user and matchers permit them, and an alert that is not permitted causes no message at all. Before each attempt it checks that the device and its user still exist. It answers Alertmanager first, so a slow push service does not cause a repeated webhook.

- `PushSender` is the interface to one push service and sends one message one time. `AlertFanOut` has the rules for all of them. There is one sender for UnifiedPush and one for FCM.
- Each device has one delivery at a time. The alerts that come in the meantime become one message, so the memory does not grow with the webhooks. A new alert ends the pause before the next attempt. At most 50 requests run at the same time.
- A failure of one device never reaches another one. An unexpected error of a sender counts as a refusal, and the log gets no text of it.
- A request to a push service, Google or Alertmanager ends after 10 seconds, with its body, and blocks no thread. `HttpRequest.timeout` of Java ends with the headers. The relay does not read the body of a UnifiedPush server.
- **UnifiedPush**: a Web Push message to the endpoint of the device, encrypted with RFC 8291 and signed with VAPID (RFC 8292). The relay makes the signing key at its first start and keeps it in the database, because a new key ends all registrations. The time to live is one day. The code uses only the JDK, because the Web Push libraries for Java have more dependencies than the two RFCs have steps. A unit test compares it with the example of RFC 8291, and a `stackTest` decrypts a message with Tink.
- **FCM**: a data message to the Firebase installation ID through the HTTP v1 API of FCM. The relay signs in with the key of the service account and without a library of Google.
- The signature has no contact address (`sub`), because RFC 8292 makes it optional and the relay does not know one. Only ntfy is tested with such a signature, so another push service can refuse it.
- An endpoint must use HTTPS and a port that exists, has no user name, and the relay follows no redirect. A private address is permitted, because a self-hosted ntfy often has one. Each user can thus make the relay send a `POST` with an encrypted body to a host of its network, and gets no answer from there.
- For a push server with a private certificate authority, the operator gives the JVM a trust store in `JAVA_OPTS`.

| Answer of the push service                              | What the relay does                                                                                                              |
| ------------------------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------- |
| 2xx                                                     | Nothing more                                                                                                                     |
| 404, 410 of UnifiedPush, 404 of FCM with `UNREGISTERED` | Deletes the device, but not if the app registered a new endpoint in the meantime                                                 |
| 429, 5xx, no complete answer                            | Tries again after 10, 20, 40, 80, 160 and 320 seconds, or later if `Retry-After` says so                                         |
| 429 of FCM without `Retry-After`                        | Tries again after 60 seconds or later, as Google asks for                                                                        |
| 429, 5xx with more than one hour                        | Drops the message                                                                                                                |
| Other                                                   | Drops the message and keeps the device, because the error can be in the relay. An example is a 404 of FCM for an unknown project |
| None, the phone has a broken key                        | Deletes the device, because nobody can encrypt for it                                                                            |
| None, the relay cannot sign                             | Drops the message and keeps the device                                                                                           |

A message that is on its way or waits for another attempt is lost when the relay stops, because a stop does not wait for the push services. The next notification of Alertmanager or the next start of the app brings the alert. Each failure writes one line to the log, without the endpoint, the device or the alert.

The operator of an own relay also needs an own Firebase project for FCM, because a key that can send to all installations cannot be public. A central relay of the project would see the fingerprints of all users and would need an operator. The app gets the public values of the project from `GET /api/v1/push` and not from a file in the build.

- Without the two FCM variables the relay offers no FCM. It does not start if only one of them is set or if the files are from different projects.
- `FcmApp.isUsable` in `core:notify` decides which Firebase settings are valid: a project ID, a sender ID, an application ID with a colon and an API key of `A` and 38 characters. The relay refuses other settings at its start, and the app ignores them, because the SDK of Firebase ends the app for some of them.
- Relays with the same Firebase project get the same installation ID of a phone. Their operators can thus see that two devices are one phone. The random ID of a device does not hide it.

#### Installation

The relay needs a JRE 21 and no other service. There are four ways to get it:

- `gradle :relay:distTar` makes an archive with a start script and all libraries. A release has this archive as `dragoneye-relay-<version>.tar.gz`, next to the APKs. `docs/src/content/docs/relay.md` has a systemd unit for it.
- `packages.relay` of the flake is the relay with its own JRE 21. Nix builds it from the source, with the lock of section 7.5.
- `nixosModules.relay` runs the package as a systemd service. It has an option for each `DRAGONEYE_RELAY_*` variable, the command `dragoneye-relay-user` for the operator, a user and a state directory of its own, and the options of systemd that take away the rights that the relay does not need. A secret is only the path of a file on the server. systemd gives the file to the service with `LoadCredential`, and an evaluation fails for a path in the Nix store.
- `packages.relay-image` of the flake is a container image, which a release publishes for amd64 and arm64 as `ghcr.io/dr460nf1r3/dragoneye-relay`.

`nix/relay-image.nix` builds the image with `dockerTools` and not with a Dockerfile, so it has the same libraries and the same JDK as the package, no base image, and an equal digest for equal sources. These decisions keep it small, about 42 MB to download:

- `jlink` makes a JRE with only the modules that the relay uses. The debug symbols are removed, which are nine tenths of the JVM in nixpkgs.
- The image has the libraries that `lddtree` finds, at their paths in the Nix store, and not the closure of the JDK. The closure has 619 MiB, with all of glibc, GCC and the desktop libraries.
- The SQLite driver only has the library for the processor of the image. It is a file outside of the archive, so the driver does not extract it at each start and the root file system can be read-only.
- There is no shell and no package manager. `java @/relay` reads the options of Java and the main class from a file, also for the commands of the operator.
- The JDK of the build machine links the JRE for both processors, so one job builds both images without emulation.

The relay runs as 65532:65532 and needs no capability. The variables of the image only set the paths, and the address `0.0.0.0`, because a container has its own network. A secret stays a file, since each process that can inspect the container can read its variables. The image has no health check of its own, because each run would start a second JVM.

The flake check `relay-image` runs the Compose file and the commands of `docs/src/content/docs/relay.md` in a virtual machine, with a push server that has its own certificate authority. It fails if the image has more than 50 MB. It does not start the image for the other processor. The flake check `relay-image-index` builds both images and their index, so an error in the image for arm64 fails the pull request and not the release. This needs no emulation, because the packages for arm64 come from the binary cache, and `jlink` and `strip` of the building machine also work on files for another processor.

The flake check `relay` starts the module in a virtual machine with Alertmanager and Caddy. It adds, limits and removes users, and opens a database from before the users. It then runs the unit, the Caddy example, the script and the commands for the users, the commands for the secret and the restore commands of `docs/src/content/docs/relay.md`, which it reads from the page. An error in the page thus fails the check, and so does a variable of the page that the module does not set.

The test stack runs the relay that Gradle builds from the checkout, because Gradle builds only what changed. The variable `DRAGONEYE_RELAY` can name another installation, for example the package.

### 4.7 Data of a profile

A store with data of a server or a user implements `ProfileData` of `core:model`, also when the data is only in memory. `AllProfileData.end` calls all of them when one of these ends happens:

| `ProfileEnd`    | Caller                                                                                                            |
| --------------- | ----------------------------------------------------------------------------------------------------------------- |
| `DELETED`       | `CascadingProfileStore`, and `AppBackups` for the profiles that a restore replaces                                |
| `MOVED`         | `CascadingProfileStore`, when the profile gets another Grafana URL                                                |
| `SIGNED_OUT`    | `Sessions.signOut` through the `SessionEnding` of `PushModule`                                                    |
| `SESSION_ENDED` | `SessionEnds`, when a session ends by itself or another user takes its place, and at each start without a session |

Each end has the same steps, and no store can prevent the end itself:

1. `PendingEnds` saves the profile ID and the `ProfileEnd` in `pending-ends.json`. From then on no store shows the data of this profile. If the storage is full, the entry is in memory until the process ends.
2. The login, the profile or the address changes. If the storage is too full for this change, the app makes it again after step 3, because the deletion can free the space. If it fails again, the user sees the error. A `MOVED` whose change fails ends here: the profile still has the old address, so its data stays and the entry is removed.
3. Each store deletes its data, also after another store failed. `forget` gives an `Outcome`, and an `IOException` counts as a failure.
4. If all stores succeeded, the entry is removed. A sign-out asks the server to revoke the token only after this step.

A change of the login method, or of the Grafana URL with a password or a token, needs a sign-out. `Sessions.signOutWith` writes the changed profile first and ends the session after it. A write that fails thus leaves the session, the token of the relay and the open form as they were, and the form shows the error. The old login cannot go to the new address in between, also if the process ends there, because `StoredSession.isFor` compares the address and the login method before each request. `SessionCredentials` deletes such a login at the next request. In this case the app does not ask the server to revoke its token.

`SessionsWithPush` leaves the relay before the change, because this needs the old profile and its token. The new profile would start a registration with the token that is about to go, so `PushRegistrar.pauseDuring` holds each registration until the end of the sign-out. If the write fails, the phone registers again.

If a store failed or the process ended before step 4, `SessionEnds` repeats the deletion at the start of the app and each minute. `DataLeftNotice` shows this above all screens as long as data is left, because the sign-out can close the screen that caused it.

The login has its own entry in `pending-ends.json`, which `core:auth` reads as `EndedLogins`. `SESSION_ENDED` and `MOVED` do not make one, because `SessionCredentials` deletes such a login. `SessionVault` gives nobody a login with an entry, so a sign-out that the phone cannot write ends the session nevertheless, also in the next process. Each write of the vault deletes these logins from the file and then their entries. A new login is thus complete at once, although a store can still be busy with the data of the old one.

If the vault cannot be read at the sign-out, the app does not know the token that the server must revoke. The write that later deletes the login reads it, and `Revocation` then asks the server. This is only for the profiles in `signedOut` of the entry. A login that a restore replaced is not revoked, because the same login can be in the backup and in use again. The request comes after the deletion and nobody waits for it, so a server that does not answer does not keep the login on the phone. There is one attempt. If the server does not answer or the process ends before the request, the token stays valid until the server ends it.

A vault that cannot be read is not a sign-out. `Sessions.state` gives `Unreadable`, a request gives `StackError.StorageFailed`, and the vault reads its file again every 5 seconds. `SessionEnds` ignores this state, so a busy Android Keystore deletes no data.

`KeySetFile` makes a new key set only if the file does not exist, or if a present master key cannot decrypt it. If the Keystore says that it has no master key although the file exists, each access fails with an `IOException` and the files stay.

Only the user can decide that a key is lost. `KeystoreMasterKey` asks with `KeyStore.getKey`, which gives null if there is no key and an exception for each other fault. `AndroidKeystore.hasKey` of Tink says no in both cases, so the app does not use it. After the answer null, `StorageKey.missing` is true and the page of the profile offers _Delete encrypted data_ with a confirmation. The text asks for a restart first, because the documentation of Android does not promise that this answer is final. During another fault, the page has no such action and names _Clear storage_ of Android as the last way.

`StorageKey.replaceMissing` asks the Keystore again and does nothing if the key is back. Otherwise it makes a new master key and a new key set. It deletes no file itself: with the new key set, each store finds that it cannot decrypt its file and starts empty, in the running process too. If the process ends between the two keys, the next start finds a master key that does not fit and makes the key set. The effect on what uses the key set:

| User of the key set                         | After the new key set                                                                      |
| ------------------------------------------- | ------------------------------------------------------------------------------------------ |
| `sessions`, the logins and the relay tokens | Empty at the next read. All profiles are signed out, and each relay needs its token again. |
| `queries`                                   | Empty, with the saved queries                                                              |
| `silence-templates`                         | Empty                                                                                      |
| `choices`, the values of the variables      | Empty                                                                                      |
| `recent`, the dashboards that were open     | Empty                                                                                      |
| `assistant`                                 | Empty, with the connections and their keys                                                 |
| `investigations`, the verdicts for alerts   | Empty                                                                                      |
| `kept`, the data for offline use            | The first access deletes each entry that it cannot decrypt                                 |
| `chats`, one file for each chat             | The first access deletes each chat that it cannot decrypt                                  |

Profiles, settings and `pending-ends.json` are not encrypted and stay. The connector of UnifiedPush has a key of its own in the Keystore. It makes a new one only for a profile that has none, so `UnifiedPushConnector` deletes a key that it cannot decrypt before each registration. FCM has no key in the app.

The deletion comes after the change, because an answer that is on its way can be saved until then. A store has to accept the same call two times. A deletion should not need a key or a readable file, because the Android Keystore can be busy. `FileQueryLogStore`, `FileSilenceTemplateStore` and `FileInvestigationStore` need both, because one encrypted file has the queries of all profiles, another one has their silence templates, and a third one has their investigations. If the deletion fails, the entry stays pending and nobody sees this data of the profile.

`WatchItems` never fails an end. If Google Play services do not remove the content of a watch, `WatchDebts` keeps this as a debt, and the start of each later change removes it. A phone without a reachable watch would otherwise show `DataLeftNotice` all the time.

A restore replaces all profiles in one write, so it does not use `CascadingProfileStore`. It gives each old ID to `AllProfileData.end` with `DELETED` after this write, and each new ID if it fails before it. At the start of the process, `PushStart` runs only after `StartRepair`, which ends an unfinished restore. `PushSync` and `SessionEnds` thus never work with the profiles of a half restore.

`ProfileStore.delete` cannot fail for its caller. The profile is hidden as soon as its `DELETED` entry is pending, and `FileProfileStore` is a store as the others, so the app also repeats the deletion of the profile itself.

An answer can also come after the deletion. `SessionHttp` of `core:auth` gives no answer to a read whose user is gone, and each store refuses a write for a profile without an owner. The store asks for the owner in the same lock or the same update as its write. If the write can wait, for example in `KeptWriter` or for the end of a refresh, it remembers the owner of its answer and writes only for this one.

| Store                                       | `DELETED`, `MOVED`, `SIGNED_OUT`                                      | `SESSION_ENDED`                               |
| ------------------------------------------- | --------------------------------------------------------------------- | --------------------------------------------- |
| `LoginData`, the login and the relay token  | Deletes, `MOVED` see `SessionCredentials`                             | Stays, the vault has deleted it before        |
| `EncryptedKeptStore`, `KeptWriter`          | Deletes                                                               | Stays, only the same user can read it         |
| `EncryptedChoiceStore`                      | Deletes                                                               | Stays, only the same user can read it         |
| `EncryptedRecentStore`                      | Deletes                                                               | Stays, only the same user can read it         |
| `FileOfflineStore`                          | Deletes the choices of the user only at `DELETED`                     | Deletes the last run, keeps the choices       |
| `FileQueryLogStore`                         | Deletes, `SIGNED_OUT` only the history                                | Deletes only the history                      |
| `FileSilenceTemplateStore`                  | Deletes, `SIGNED_OUT` nothing                                         | Stays, only its user can read it              |
| `CachedShares`, the files for other apps    | Deletes the files of all profiles                                     | The same                                      |
| `FileProfileStore`, the profile itself      | Deletes only at `DELETED`                                             | Stays                                         |
| `SurfaceReadings`                           | Deletes, also the choices of a widget                                 | Deletes the values, keeps the choices         |
| `KnownDashboards`, `PanelResults` in memory | Deletes                                                               | Deletes                                       |
| `WatchItems`, the content on a watch        | Removes the content                                                   | The same, with the problem `SIGNED_OUT`       |
| `ShownNotifications`                        | Removes the notifications and the alerts in state                     | The same, but the message about the end stays |
| `FileNotificationStore`                     | Deletes the choices of the user only at `DELETED`                     | Stays                                         |
| `FileAssistantSettings`                     | Removes the choice only at `DELETED`. `MOVED` turns the assistant off | Stays                                         |
| `FileChatStore`                             | Deletes                                                               | Deletes                                       |
| `FileInvestigationStore`                    | Deletes                                                               | Deletes                                       |

The file name and the address of a shared file can be read by the receiver, so neither of them has the profile, and `CachedShares` does not know to whom a file belongs. Each end thus deletes the shared files of all profiles. This costs nothing, because they live for one hour at most and the user can share again.

To add a store:

1. Implement `ProfileData`, and decide each `ProfileEnd` in a `when` without `else`. Data that must stay after `SESSION_ENDED` needs the owner of `ProfileOwners`, which is a digest of the Grafana URL and the login name.
2. Register the class in a Hilt module of its own Gradle module, with `@Binds`, `@IntoSet` and the return type `ProfileData`. The parameter has the type of the class and not of its contract.
3. Add a subclass of `ProfileDataContract` of `testing:fakes`. It writes an answer before and after each end, and the next owner must not see it.
4. Hide data in a file while `PendingEnds` has an end that deletes it. A store that asks `StoredProfileOwners` for its owner needs nothing for this, unless `SESSION_ENDED` also deletes all of its data. It then gives `StoredProfileOwners` the rule `hasEndOf`, as `FileChatStore` and `FileInvestigationStore` do. A store without an owner takes the flow of the pending ends, as `FileSurfaceStore` does, and `PendingEndTest` checks it.
5. Add a line to the table above.
6. If the store opens a file, add a `ProfilePart` or a `SettingPart` with the name of the file, or a reason to `BackupPartTest` ([specs/backup.md](specs/backup.md)). This also applies to a file without data of a profile.

`ProfileDataTest` in `architecture-tests` fails when one of these is no `ProfileData`:

- A class that implements a contract with the suffix `Store` and takes a profile.
- A class that has a map with a profile in its key, also as a part of the key.
- A file of the source that uses a DataStore, `SealedStorage`, a `File` or another way to the storage of the phone. The source does not show what is in a file, so a file without data of a profile needs a reason in `FILES`.

It also fails when a `ProfileData` is not in the set or has no test with the contract. The map `EXCEPTIONS` in the test needs a reason for each class that it leaves out. `ProfileStoresTest` proves with examples that the search finds each of these forms.

`OwnedScreens` closes all screens for another owner, and `OwnProfile` ends for the view models of the old one (section 5.2). A view model of a feature thus needs no rule here.

Another value that is only in memory can use the owner in place of the contract: `ProfileOwners` of `core:model` says whose data the profile has now, and `KeptFeed` drops its memory for another owner. `SilenceProblems` shows a problem only to its owner. `ProfileMemoryTest` finds each class with a value of a profile in memory, whatever its type is, and needs the rule of each one. This includes the view models of `app` and `feature:settings`, which can live longer than a screen.

## 5. User interface

### 5.1 Design direction

DragonEye is a tool for operators, frequently used under stress. The direction is calm and precise, with expression reserved for the state that needs attention.

Each screen has at most two hero elements. Only these combine shape, motion, emphasized type and strong colour. All other elements stay quiet.

| Screen         | Hero element                                            |
| -------------- | ------------------------------------------------------- |
| Dashboard list | Starred dashboards                                      |
| Dashboard      | Stat and gauge panels. A threshold change morphs shape. |
| Alert list     | Summary of firing alerts by severity                    |
| Alert detail   | Alert state and the silence action                      |
| Query console  | The result graph                                        |

A stat panel with one number is a low card on a phone and in two columns. The number has the size of the severity cards of the alert list and starts at the edge of the card, after its status mark. The card is neutral. Only a warning or a critical value gives it the container colour of this severity, so a screen of good values stays quiet. The mark has the shape of the severity, because the colour is never the only sign. The colour modes "background" and "none" of Grafana keep their meaning: the first one always fills the card with the colour of the value, and the second one uses neither a colour nor a mark. The full-screen panel, the widget and the grid of a wide screen keep the large number.

### 5.2 Rules

- **Motion**: springs from `MaterialTheme.motionScheme` only. No hardcoded `tween` and no inline spring values. Spatial specs for position, size and shape. Effects specs for colour and opacity. Fast specs for small components, default for sheets, slow for full-screen transitions.
- **Spacing**: only the roles of `MaterialTheme.spacing`, described below. The same role has the same value on every screen.
- **Shape**: more than one shape family. Pills for chips and filters, rounded squares for the FAB, `MaterialShapes` for status marks. State changes use shape morphing, not a cross-fade.
- **Colour**: dynamic colour from the wallpaper, with a static DragonEye scheme as the alternative. Use secondary, tertiary and the surface container levels, not primary only.
- **DragonEye scheme**: the colours come from `docs/logo.svg` and `docs/src/styles/colors.css`, so the app, its icon and the documentation look the same. Amber (`#FFB300`) is the primary colour in the dark theme and a dark orange (`#B0380F`) in the light one, because amber has too little contrast on a light surface. The secondary colour is a brown and the tertiary colour a copper, and the surfaces are the browns of the documentation. Material Color Utilities calculates the tones of each role for the three steps of contrast. `BrandColors.kt`, `BrandMediumContrast.kt` and `BrandHighContrast.kt` in `core:ui` have the result.
- **Severity colour**: severity and threshold colours must mean the same in each theme. They use fixed roles, harmonized with the dynamic palette. The primary colour can be amber too, so the hue of a warning stays at least 18 degrees away from it, and the area of a warning from the primary container. Severity is never shown by colour only. It also has a shape or an icon.
- **Typography**: emphasized styles for headlines, stat values and primary actions. Baseline styles for all other text.
- **Components**: Floating toolbar (not `BottomAppBar`) for dashboard actions. `ExtendedFloatingActionButton` for the create action of a screen, through `AddButton` of `core:ui`. No screen has more than one. `FloatingActionButtonMenu` is only for a screen with several create actions. `LoadingIndicator` and wavy progress indicators for loading and refresh.
- **Buttons**: each button is one of `core:ui`. It has the height, the colours and the place of its icon, and a feature only sets the text. An icon in a button of normal height has 20 dp and a gap of 8 dp to the text (`iconGap`). A button that opens a menu or a list of choices can have a down arrow after its text. There is one drawable for the down arrow and one for the plus icon.
- **Main button**: the main action of a form, a sheet or a page of the setup is a `MainButton`. It is filled with the primary colour, has the full width and is at least 56 dp high. Its text has the style `titleMediumEmphasized` and wraps with a large font. In a sheet it is completely visible above the keyboard, if necessary after a scroll. A button in a card, a notice or an empty screen is not a main button. The page that asks about updates has no main button, because both answers must be equally easy to see. It has two `SecondButton` with the size of a main one (`mainButtonSize`). A `SecondButton` below a main one has this size too.
- **Rank of a button**: the look of a button shows its rank in its group. A group has at most one `FirstButton`, which is filled, for its main action. The next action is a `SecondButton`, which is tonal, and each other one is an outlined `OtherButton`. A group without a main action starts with the `SecondButton`, also if it has only one button. After a `MainButton`, the next action is a `SecondButton` too. The date and the time of a moment are two values of one field and not a group, so both are a `SecondButton`. On an area in the colour of a severity, the buttons after the first one are a `NoticeButton`, which has its outline and its text in the colour of the text of the area. The contrast is at least 4.5:1 on the areas of all severities.
- **Text buttons**: they are only for dialogs, for the title of a sheet or a floating toolbar (`BarTextButton`), for an action at the start of a line (`EdgeTextButton`), for example _Add matcher_, and for the action of a section at the end of its heading (`HeadingAction`), for example _Clear_. The last one has the colour `onSurfaceVariant`, because the content of the section is more important.
- **Buttons with a menu of variants**: a `SplitButton` has an action and an arrow that opens its variants, for example _Silence_ with the durations. It looks like a `SecondButton`, or like a `NoticeButton` on an area in the colour of a severity. The `BarSplitButton` on the floating toolbar of a dashboard is filled, because the refresh is the main action there. `SummaryButton` shows one value and the number of the others, for the variables of a dashboard.
- **Choices**: one value of a few is a `ConnectedChoice`, and several values of a few are a `MultiChoice`, for example the days of the quiet hours or the states of the alert list. The buttons of a `ConnectedChoice` have a gap of 2 dp, and the chosen one is a pill in the primary colour. If the value is none of the buttons, no button is chosen. The buttons of a `MultiChoice` are separate, because each one is on or off for itself. A button that is not chosen has the colour `surfaceContainerHighest`, so it is visible on a screen, a sheet and a card. A `ConnectedChoice` without another button next to it fills the width, and each button gets an equal part of the space that the labels leave. A long list of choices, such as the quick time ranges, has a `ChoiceChip` for each one.
- **Chips**: each chip is a component of `core:ui`, and all of them are pills. `ChoiceChip` is on or off and has a check if it is chosen. `MenuChip` opens a menu of filters and is chosen if one of the entries is. `ActionChip` proposes a value or adds something. `RemovableChip` is a part of a filter or a tag that a tap removes. It has an X, and TalkBack says what the tap removes. All icons in chips are 18 dp.
- **Labels, matchers and tags**: each one is a `Pill` of `core:ui`, and `LabelChips` has all labels of an alert. The name has the normal weight and the value is bold. The colour shows whether a tap does something: a pill that only informs is grey (`surfaceContainerHighest`), and one that reacts to a tap has the colour `secondaryContainer`. The grey pill is visible on a screen, on a sheet and on a card with the colour `surfaceContainer`, but not on `surfaceContainerHigh` in the light theme. A long value has several lines, except in a `RemovableChip`, which ends after three lines with an ellipsis. The corners keep the radius of one line, because rounder ones would cut the text. A row of a list has labels and tags as one line of text, because pills would make each row higher.
- **Rows**: each row of a list is a `ListRow`, `RadioRow`, `CheckRow` or `SwitchRow` of `core:ui`. The icon, the radio button and the switch are in the vertical middle of the row, also if the row has several lines. Material moves them to the top of a tall row by default. A row of a list in which the user can select several elements is a `SelectableRow`. A long touch starts the selection, and then a tap changes it. `SelectRow` has a name, its value below it and an arrow, and it opens the page of a `PageStack` with the choices, for example for a variable or a column of a table. A row with an action for a swipe is in a `SwipeRow`, which shows the icon and the name of the action below the row and gives TalkBack the same action.
- **Cards**: each neutral card is a `ContentCard` of `core:ui`. It has the colour (`surfaceContainer`) and the corners (`large`) of a row, so it is visible on a screen and on a sheet. The whole card reacts to a tap if it opens something. A card that is not active, for example a silence after its end, has the colour `surfaceContainerLow` and quiet text. It is only for a screen, because a sheet has the same colour. A card with a meaning has the colour of the meaning, for example `NoticeCard`. The large area at the top of a screen, the panels of a dashboard, the segments of a list and the boxes for code are not neutral cards.
- **Menus**: each menu is a `Menu` that `OverflowMenu`, `MenuButton`, `MenuAnchor` or the `BarMenu` of a top bar opens. All of them are in `core:ui`. Its entries are in rounded groups, for example the entries of the screen and then those that all top-level destinations have. An entry can have a second line in a smaller font below its name, for example the login of a profile. TalkBack reads both lines together. An entry without an action, for example the number of tokens of a chat, is a text and no button. A chosen entry has a check and an own shape, not only another colour. A menu in which the user can choose several entries stays open after a tap. A menu that is higher than the window scrolls.
- **Input fields**: each text field is an `InputField`, a `SecretInputField` or a `SearchField` of `core:ui`, or the `QueryField` of `core:queryview`. All of them take their colours, corners and border from `InputLook`. The container is `surfaceContainerHigh`. In a sheet or on a card, whose own colour is too close to this one, it is `surfaceContainerHighest`. In a dialog, whose own colour is `surfaceContainerHigh`, it is `surface`. The pages of a sheet, `ContentCard` and the dialogs set this for the fields on them. A field has no outline. With the focus it has a border of 2 dp in `primary`, and with an error in `error`. The border is around the container and not around the text below it. A field with one line has corners of 28 dp (`extraLarge`), which are round ends at the usual height of 56 dp and stay clear of the label with a large font. A field that can have several lines has the corners `large`. A form has the label in the field, above the text when there is one. A search only has a placeholder, and only a search has an icon at the start. The end has at most one action, for example _Clear_, _Add_ or _Show_. TalkBack reads the label and the error with the field.
- **Navigation**: four top-level destinations: Dashboards, Alerts, Query, Logs. Until a profile exists, the app starts with the onboarding. Settings and profiles open from the top bar, and the notification settings from the settings. A touch on a notification makes its profile active and opens the alerts of its group, the silences if it is about a silence, or the profile after an error. It adds a screen to the open ones, below the app lock, so typed text stays. A shared link does the same with its dashboard. Its sheet with a question or a message opens after the unlock. A touch on a widget, the tile or a shortcut closes the open screens and shows its own, also below the app lock. The silences and the alert history open from the top bar of the alerts. The targets and the rules open from the menu of the console, and the stack health from the menus of the console and of the alerts. A top bar has at most three icons and `OverflowMenu`, which is always the last one. While the active profile has an [assistant](specs/ai-assistant.md), its icon is the last one before the menu. A screen that has three icons already then moves the least used one into its menu.
- **Owner of the screens**: the open screens belong to the active profile, its Grafana URL and its user. If one of them changes, or the session ends, `app` closes all screens except the first one and deletes the saved state and the view model of all of them, also when it finds this at its start. This applies to each screen, because a filter, a search text and an open dashboard say as much about a company as a query. There are three exceptions. What somebody opens or types without a session stays after the login, for example a link, but not if another user had the last session. The app lock is not a change, so the screens stay behind it. The alert list belongs to all profiles while it shows them together (next rule). A link of another profile opens after the old screens are closed.
- **Shared alert list**: a screen always reads the active profile, also a detail that opens from the alerts of all profiles. The alternative was a profile in the key of each screen, but the detail leads to the rule, the logs, the silences and from there to each other screen, so all features would need it. An alert of another profile thus first makes its profile the active one and then opens. This closes the screens of the old profile, and the shared list stays with its state and its view model. Back leads to the same place in it. The other destinations then show the profile of the alert, as after a touch on a notification. A new user or another Grafana URL of one of the profiles and a deleted profile replace the list, because it knows alerts of each of them. The end of a session does not, because the other profiles stay in use. Only the list of the navigation bar can be shared. A list from a link has a filter for the alerts of one profile and closes with it. `AllOwners` in `app` has the rule.
- **Guard of the view models**: a view model lives until the shell closes its screen, and it can have a query from a link that did not run yet. Each view model thus reads the active profile from `OwnProfile`, which gives null for good after another profile, another Grafana URL or another user follows. A view model then sends no request and writes nothing. Hilt gives a view model and all its parts the same `OwnProfile` (`@ViewModelScoped`), and it takes its owner when it is created, because the first write of a screen can be its first look at the profile. The end of a session is not enough for this, because each request then fails with "signed out" and the same user can sign in again. The implementation is `GuardedProfile` of `core:auth`, with the same rule for the owner that the shell uses. A view model that shows all profiles together reads them from `OwnProfiles`, which applies the rule to each profile. A profile with another user leaves the list for good, and the others stay. The implementation is `GuardedProfiles`. `feature:settings` has no guard, because it manages all profiles.
- **Top bar**: each screen has `ScreenTopBar` of `core:ui`, also with a back button. The title is large and bold (`headlineMediumEmphasized` with the weight Bold), and the icons are in one pill on the same line. Without an icon there is no pill. The age of the data is below the title. The height is 64 dp, or more with a large font, and it is the same without the age, so nothing moves when the data arrives. A title that is too long first gets smaller, down to the size of `titleLarge`, and then ends with an ellipsis before the pill. A button with a container of its own, for example _Reset zoom_, is next to the pill and not in it. A choice that applies to the whole screen is a `BarMenu` of the bar, a button with a text in a pill of its own before the icons. Its text has at most 120 dp, or less if the title needs the space, and ends with an ellipsis. The title gets smaller for it, but is only cut when 48 dp of the text are left. The icons always keep their size. A screen gives them as `BarActions`, with the one that the user needs most at the start. A bar has at most three icons and the menu, with the assistant as one of them, and one icon next to a `BarMenu`. The other actions are in the menu. With a font scale above 1.3, more icons move into the menu until the title is complete in its smallest size. The assistant and the menu stay. If a bar has only one icon and no menu, the icon stays too, because the menu would need the same space. If the title does not fit without the icons, it is still cut. The `BarMenu` opens below the bar and ends where the icons end, also in a pane and in a language from right to left. A screen that shows its title in the content gives the bar no title. The bar keeps its layout on a scroll and only changes the colour of its container while content is behind it. At the start of the page it always has the colour of the page, also during and after a pull to refresh. The colour comes from the position of the page and not from the scrolled distance, because the scroll behaviours of Material also count the distance of a pull. Thus, a screen with such a bar has a `BarScroll` from `rememberBarScroll`, and `Modifier.barScroll` on its `Scaffold`. The shared lists and columns connect themselves with the bar, and an own list needs `Modifier.belowBar`. The bars of a dashboard and of an alert leave the screen on a scroll down and come back on a scroll up. They have `rememberHidingBarScroll`.
- **Profile selector**: with two or more profiles, the top bar of the dashboard list has a `BarMenu` with the name of the active profile, next to the pill with the settings icon. With one profile it is not there. The menu has all profiles in the order of the settings, and the second line of an entry says who is signed in. A choice makes the profile active, and the shell then closes the screens of the old one. A profile without a session can be chosen too. The selector needs no network and is also there while the list loads or shows an error, so the user can leave a stack that does not answer. A long name is cut, but TalkBack reads all of it. In a window of 320 dp with a font scale of 2, the title is cut too. The selector is `profileSelector` of `feature:settings`, because only this feature knows all profiles. `feature:dashboards` has a parameter for it, and `app` connects both. The list of the alerts of the navigation bar has the same button as `alertProfileSelector`. Its first entry is _All profiles_, and the button then has the text _All_. The choice of a profile ends this and opens the list of the profile. A list from a link has no selector.
- **Selection**: while rows are selected, `SelectionTopBar` replaces the top bar, with the number, a button that closes the selection and _Select all_. With a large font the title is only the number, so the button fits. The actions for the selection are on a `FloatingBar` at the bottom, and a row has no swipe action of its own. The gesture for back ends the selection.
- **Sheets**: each sheet is a `ChoiceSheet` of `core:ui` whose content is a `ChoicePage`, or a `ChoiceForm` if the content scrolls as a whole. Both have the title, an optional explanation below it, and a button with an X at the end of the line of the title. A `ChoicePage` can also have a mark before the title and a text button before the X. With a large font, the text button is below the title if a word of the title would not fit next to it. The title and the X stay when the content scrolls. There is no drag handle. The X, a swipe down and the gesture for back close the sheet. A sheet with several pages has a title and the X on each page. The title of a sheet has at most four lines. In a pane next to a list, the same page has no X.
- **Errors**: an error has one of two looks. An error of a service is an `ErrorCard` or a `NoticeCard` of `core:ui`, with the mark of the severity, a title and the text of the error. An input that is wrong is a `ProblemText` below the input. It is small (`bodySmall`), has the error colour and has the small mark of a critical severity at its first line. A screen reader reads the text and not the mark, and it says a new error without a touch. The text of an error from Prometheus can be selected.
- **Dialogs**: a question is a `QuestionDialog` of `core:ui`, and a question before a deletion is a `DeletionDialog`. The button that does the action is filled with the primary colour, or with the error colour if it deletes something. The button that closes the dialog without a change is a text button. The content of a `QuestionDialog` can be more than a text, for example a field, and the action can be disabled until the content is complete. A question whose answer can do harm has a status mark above its title. `TimeDialog`, `DateDialog` and `DateRangeDialog` ask for a time, a day and a period. They have the two text buttons of Material.
- **Height of a sheet**: a sheet opens at the height of its content and does not shrink when an answer arrives. `AwaitedContent` of `core:ui` shows the loading indicator at the height of one row. The states that fill a screen (`LoadingState`, `EmptyState`, `ErrorState`) are not for a sheet. A sheet for work with the screen behind it, for example the chat of the assistant, uses `opensHalf` and starts at half the height. The user can pull it up, and it opens fully with the keyboard. Its last row stays at the bottom of the window at each height.
- **Adaptive layout**: by window size class. Compact has a navigation bar and one pane. Medium has a navigation rail and list-detail. A detail that opens from another feature, without its list, has the full width and a back button. A dashboard has one, two or all columns of the grid of Grafana, by the width of its pane (section 6.1). No fixed orientation. A pane next to a screen is a `SidePane` of `core:ui`.
- **Formatted text**: a text in Markdown from outside the stack is a `FormattedContent` of `core:ui`. It has no images and no HTML, and a link opens only after the confirmation of `addressOpener()`. A table and a block of code scroll sideways in themselves. One text shows at most 2,000 lines, 600 cells, 20 columns for each table and 300 items of lists, and a line says how many are missing. The time to read a text grows only with its length, because a model can write any text. A mark is thus found by `marksIn` and not by a regular expression.
- **List in a page**: a list that scrolls inside a card is `InnerList` of `core:ui`, and a long text has `Modifier.innerScroll()`. A swipe that starts in it moves only its rows, also at the first and the last row, so the page and its top bar stay. If all rows are visible, the swipe moves the page. If the list is higher than 60% of the window, there is not enough space beside it for a swipe on the page. A new swipe at its end then moves the page. The inner list has no `Modifier.belowBar`, so its position does not change the colour of the top bar. If the bar can leave the screen, it needs `rememberHidingBarScroll`, because the behaviour of Material takes each scroll before the list gets it.
- **System**: see section 5.3.

#### Spacing

All values are on a grid of 4 dp. `core:ui` defines them next to the shapes and the motion.

| Role           | Value                   | Use                                                                                                 |
| -------------- | ----------------------- | --------------------------------------------------------------------------------------------------- |
| `screenMargin` | 16 dp, or 24 dp if wide | From the edge of the window to the content, and from the last content to the navigation bar         |
| `sheetMargin`  | 24 dp                   | From the edge of a sheet, a pane or a full-screen state to its content                              |
| `barInset`     | 4 dp                    | What the top bar of Material already has between its edge and the last action                       |
| `contentTop`   | 8 dp                    | From the top bar to the first content                                                               |
| `sectionGap`   | 24 dp                   | Between two sections. A section is a heading with its content.                                      |
| `partGap`      | 16 dp                   | Between two parts of a card, a form or a sheet that are not alike, for example a field and a button |
| `headingGap`   | 8 dp                    | Between a heading and its content                                                                   |
| `cardGap`      | 8 dp                    | Between two cards or two panels, in both directions                                                 |
| `cardPadding`  | 16 dp                   | From the edge of a card to its content, on all sides                                                |
| `itemGap`      | 8 dp                    | Between two elements of a section or a card that are below each other                               |
| `chipGap`      | 8 dp                    | Between two chips or two buttons, in both directions                                                |
| `chipPadding`  | 12 dp                   | From the start and the end of a chip to its text                                                    |
| `markGap`      | 12 dp                   | Between a status mark and its text. The rows of Material have the same gap.                         |
| `iconGap`      | 8 dp                    | Between an icon and its text                                                                        |
| `lineGap`      | 4 dp                    | Between two lines of text that belong together                                                      |

A window is wide from 600 dp, which is the medium window size class. `WindowWidth` has this width, and the 840 dp from which a list has its detail next to it. Sections are three times as far from each other as the elements in them, so the groups are visible without lines.

- The visible gap decides, not the gap between the touch targets. Material reserves 48 dp of space for a chip of 32 dp, and this makes the gap between two rows three times as large as the gap in a row. `ChipRow` removes this space, and Compose still extends the touch area of a small element to 48 dp. Two rows are 40 dp apart, so the areas of two rows meet between the chips. A touch on a chip always reaches this chip.
- Connected buttons are at least 48 dp high and 48 dp wide, because Material adds space around a narrower one. The gap between them is the 2 dp of Material, in both directions. The segments of a list have the same gap, and both values come from Material and not from a role.
- `screenPadding` is the only margin of a screen. It adds the insets of the system bars, so a list scrolls behind the navigation bar and its last row stops one margin above it. If a button floats there, the list ends one margin above the button. The button itself is one margin from the edges, also in a wide window, where Material leaves only 16 dp.
- The pill of the top bar has a visible container, so it ends at the content edge.
- The title of the top bar, the headings, the text and the cards start at the same line. The content of a list or a form is at most 720 dp wide and stays at this line, because a centred column does not start below its title. A grid of cards uses the full width.
- A detail next to a list starts at the height of the first content of the list.
- A text button and an icon button have no visible container, so their label or icon is on the content edge and the space of Material around it continues into the margin. `EdgeTextButton` does this at the start of a line and `iconAtEnd` at the end. A component with a visible container, for example a chip or a switch, has its container on the edge.
- All buttons in one row have the same height. A button next to connected buttons uses `ConnectedButtonHeight`.
- The buttons below a full-screen chart have the same width. `EqualButtons` places them below each other if a label does not fit in its half, and it centres a single button.
- A role is not for the size of an icon, a stroke or a component. The drawing of a chart follows Grafana (section 9.5) and does not use the roles.

The layout components of `core:ui` apply these rules: `ScreenTopBar`, `SelectionTopBar`, `FloatingBar`, `RefreshList`, `ScreenColumn`, `ListWithDetail`, `Section`, `ChipRow`, `ConnectedChoice`, `Choices`, `ListRow`, `InfoRow`, `RadioRow`, `CheckRow`, `SwitchRow`, `SelectableRow`, `SelectionMark`, `SwipeRow`, `CardColumn`, `ChoiceSheet`, `ChoicePage`, `ChoiceForm`, `AddressHost`, `AddButton`, `FirstButton`, `SecondButton`, `OtherButton`, `NoticeButton`, `SummaryButton`, `BarTextButton`, `BarSplitButton`, `EdgeTextButton`, `EqualButtons`, `Fact`, `NoticeCard`, `ErrorCard`, `InputField`, `SecretInputField`, `SecretField`, `SearchField`, `AdvancedSection`, `CertificateSwitch`, `MainButton`, `SplitButton`, `RemovableChip`, `Pill`, `LabelChips`, `ChoiceChip`, `MenuChip`, `ActionChip`, `MultiChoice`, `ContentCard`, `HeroCard`, `QuestionDialog`, `DeletionDialog`, `TimeDialog`, `DateDialog`, `DateRangeDialog` and `ProblemText`. A feature only sets the gaps inside its own cards.

A component that more than one place needs is in `core:ui`, and no feature builds it from the parts of Material again. Section 8.3 has the rule of detekt that enforces it.

### 5.3 Platform features

DragonEye uses the newest features of Android and Jetpack that fit the app. `compileSdk` and `targetSdk` follow the latest stable API level. Compatibility code exists only down to the minimum SDK.

| Feature                    | Use in DragonEye                                                                                                                              |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------- |
| Predictive back            | Mandatory on each transition: back to home, between screens, sheets, search, panes                                                            |
| Shared element transitions | Dashboard card to dashboard, alert row to alert detail, panel to full-screen panel                                                            |
| Edge-to-edge               | All screens, with correct insets for bars, cutouts and the keyboard                                                                           |
| Dynamic colour             | Default theme. Themed (monochrome) launcher icon. The settings offer the colours of DragonEye instead, and a light or dark theme.             |
| Splash screen API          | Animated start, no custom splash activity                                                                                                     |
| Haptics                    | Feedback on refresh, silence, threshold and state changes, only through `LocalHapticFeedback`. A test with `FeltHaptics` covers each of them. |
| Notifications              | Channels by severity, one group for each alert group, direct actions, a Live Update for an own silence that ends, a colour by severity        |
| App widgets (Glance)       | Firing alert count. One stat panel. The chart and the last values of one time series panel.                                                   |
| Quick Settings tile        | Firing alert count, opens the alert list                                                                                                      |
| App shortcuts              | Starred dashboards, alerts, new silence                                                                                                       |
| Adaptive and desktop       | List-detail panes, foldables, desktop windows, keyboard shortcuts, pointer hover                                                              |
| Per-app language           | English and German, more through Weblate. The selection is in the system settings, and the settings of the app open it.                       |
| Baseline profile           | Fast start and smooth scroll in release builds. The APKs have the profiles of the libraries and a recorded profile of the app (section 7.6).  |

Predictive back and shared element transitions use the Navigation 3 and Compose APIs. No transition can replace the system back preview with a custom animation that ignores the gesture progress.

#### Platform rules that affect the app

- **Local network permission.** With `targetSdk` 37, access to a private address (RFC 1918, link-local, `.local` names) is blocked until the user grants `ACCESS_LOCAL_NETWORK`. The app requests it when the user saves a profile with a new private address, and says why before the dialog of Android appears. `LocalHosts` of `core:auth` decides which host is private, also for IPv6 (unique local and link-local). A refusal does not stop the profile, because a VPN can also lead to a private address. A blocked connection ends in a timeout, so the app checks the permission before it reports that the server is not reachable.
- **Certificate transparency.** It is on by default with `targetSdk` 37, but not for a domain whose trust anchors include the user store. A profile for a server with a private certificate authority needs the user store, and this turns certificate transparency off for that connection.
- **Live Updates.** The platform guidance names alerts as an inappropriate use, so an alert notification is not a Live Update. The user starts a silence, so the app uses one for the notification of a silence of the user that ends soon (section 6.4). It needs the permission `POST_PROMOTED_NOTIFICATIONS`, which Android grants at the installation, and the user can turn the Live Updates of an app off in the system settings.
- **Notification cooldown.** The system lowers the sound of repeated notifications for up to two minutes. The app updates the notification of an alert group and does not post a new one for each alert.
- **Background work.** WorkManager quotas apply also to an app in the active bucket. A permanent foreground service for polling is not possible. Push is the path for alerts that are urgent.
- **Background audio.** Playback from the background fails without a foreground service. The alert sound comes from the notification channel, not from a player in the app.
- **Predictive back.** With `targetSdk` 36 or later, `onBackPressed` is not called. The app uses only Navigation 3, `BackHandler` and `PredictiveBackHandler`, and it does not intercept back at the root.
- **Large screens.** With `targetSdk` 37, the system ignores orientation and resize restrictions and gives no opt-out.
- **Old values.** A value on the home screen that is older than 30 minutes, or whose last refresh failed, is grey, with a clock and its time. After 30 minutes the app has missed two refreshes. A value that the app never read is a text with the reason, and never `0`. If the whole reason has no space, the mark of the reason takes its place, and TalkBack reads the reason. The end of the session deletes the values of the profile, so its widgets only say _Signed out_. A refusal of the server (status 403 or 404) also deletes the value, on a widget and on the watch, because the user must not see it any more.
- **Quick Settings tile.** The tile starts the app with `startActivityAndCollapse` and a `PendingIntent`. Android refuses an `Intent` there since `targetSdk` 34.
- **Chart widget.** The first line has the title of the panel and the time of the data. Below it are the last values in large text, each with the mark and the name of its line, and then the chart. The values take the place of the legend. A low widget has one value and a chart without axes. A widget from 170 dp in height has as many values as fit with names that can be told apart, and a chart with axes from 72 dp. If the panel has more lines than places, the last place has the number of the others. With a large font, the chart loses its axes first, then the chart leaves, then the first line, and never the value. A line whose colour is the one of a threshold has the mark of the severity. An old chart is grey. The widget has no annotations, no notices and no cursor.
- **Chart picture.** Glance cannot draw a path, so `ChartPicture` of `core:chart` draws a picture with the model, the colours and the drawing functions of the panel in the app. Android refuses a widget whose bitmaps need more than one and a half screens with four bytes for each pixel, and with `targetSdk` 37 this is an exception. Each size of the widget has one picture for the light theme and one for the dark theme, so the launcher changes the theme without the app. All of them together use at most a half of the limit. If they need more, they have fewer pixels. The widget has the exact sizes that the launcher gives, because a picture for another size would have a stretched text.
- **Widget sizes.** The metadata of a widget has its smallest size and no largest one. `WidgetScale.sizes` has the sizes with an own layout, and Android takes the nearest one that fits. `WidgetRoom` measures the texts with the font size of the phone and divides the space for all widgets. The value takes the largest step of `WidgetText` that fits. The reason of an old value leaves first, then the time, then the title, and never the value. An old value without its time has the clock next to it. Only a title or a name can end with an ellipsis. Several values are there only if their names can be told apart. If no name fits behind a value, it is above the value. The stat widget and the chart widget are at least 180 dp wide, because a value with a unit does not fit into two cells with the largest font. The chart widget is at least 110 dp high.

The behaviour change pages of [Android 16](https://developer.android.com/about/versions/16/behavior-changes-16) and [Android 17](https://developer.android.com/about/versions/17/behavior-changes-17) are the source of these rules.

#### Languages

- The strings of a module are in `values` (English) and one folder for each other language, such as `values-de`. `localeFilters` in `dragoneye.application.base.gradle.kts` is the list of the languages that the app offers. It removes the other languages of the libraries, because a screen would otherwise mix two languages. It also keeps a translation out of the app that has only started.
- English and German are complete. A change of a text changes both in the same commit, and an architecture test compares each string and each quantity of a plural in all modules, with their arguments.
- The other languages come from [Hosted Weblate](https://hosted.weblate.org/), and they can have gaps, for which Android shows the English text. A new English text thus does not have to wait for all translators, and `MissingTranslation` of Android Lint is off. The architecture test refuses an argument that the original does not have, because the app would stop there, a text without an original, and an empty text. A plural can have more quantities than in English, and one of them can leave out the number.
- Weblate has one component for each file with strings, and it finds them by their name `src/main/res/values/strings.xml` or `strings_<part>.xml`. The architecture test refuses a text in another file, because no translator would see it.
- The app of Weblate on GitHub sends a pull request from the branch `weblate-dragoneye-dragoneye`, whose name nobody can change, so `scripts/check-branch-name.sh` permits it. The pull request has one commit `chore(l10n): update translations`. The commit has no names, and the changelog leaves it out. The commit that adds a language to `localeFilters` is a `feat`.
- A name that no language translates, such as `UnifiedPush`, has `translatable="false"`.
- Dates, times, durations and counts follow the language of the app. The value of a panel with a unit follows Grafana (section 9.5), which writes it in English.

#### Appearance

- The choices of colours and theme are in the settings of the app, not in a profile. The app has its own setting for the theme, although Android has one for all apps. The theme goes to Android with `UiModeManager.setApplicationNightMode`, so the splash screen and the system bars follow it.
- The app applies a choice at once. The first frame waits for the stored colours, because the app would otherwise start with the wrong ones for a moment.
- The setup of a widget has the same colours as the app. The widgets follow the theme and the wallpaper of the phone, because the launcher draws them.

### 5.4 Accessibility

- Contrast is 4.5:1 for normal text and 3:1 for large text and chart lines.
- The second button on an area with a meaning is `NoticeButton` of `core:ui`. It has the colour of the text of the area, because the usual colour of an outlined button is only for a surface. On the amber area of the dark theme it had 3.75:1.
- When the system has animations removed, the app uses the standard motion scheme with no spatial movement.
- The app follows the system contrast setting with three steps: standard, medium and high. The colours of the wallpaper come from Android with the contrast. The colours of DragonEye and of the severities have an own set for each step. A test calculates the contrast of each text and icon colour on its container for each set.
- Touch targets are 48 x 48 dp minimum. The comparison with a reference image also checks each clickable element, so each screen in each test image has this check.
- Each chart has a text alternative: the series names with the last, minimum and maximum values.

## 6. Features

### 6.1 Dashboards

- List and search dashboards and folders (`/api/search`).
- Show starred dashboards first.
- Below them, show up to four dashboards without a star that the user opened last (_Recent_), the newest one first. `RecentDashboards` notes a dashboard in `DashboardLoader`, which the dashboard and its full-screen panel use for each way to them: the list, a link, a widget or a shortcut. It does this when there is something to show, also from the saved data, so a refused dashboard is not noted. The store has only the UID and the time. The title comes from the list of all dashboards, so the section never has a deleted dashboard or one without access, and it needs no request of its own. A card has the time as "Just now", "5 minutes ago", "Yesterday", the weekday or the date (`TimeText.visit`). The section is not there during a search. In a wide window, more than two cards are in a row, as for the starred ones.
- Load a dashboard (`/api/dashboards/uid/:uid`) and draw its rows and panels. A pane narrower than 600 dp has one column, one narrower than 840 dp has two, and a wider one has the grid of Grafana. A panel without a size has 6 of its 24 columns and 3 rows, as in the conversion of Grafana.
- In one column, two consecutive stat panels with one number are next to each other in a low row. The last one of an odd group has the full width. In a pane narrower than 300 dp times the font scale, each card has its own row. The height comes from the options of the panel and not from the result, so it does not change when the data arrives ([Panel types](specs/panel-types.md), section 6).
- Run panel queries through Grafana (`/api/ds/query`), so the data source credentials stay in Grafana.
- Time range picker, refresh interval, pull to refresh.
- One button above the panels has the main value of the variables and opens a sheet with all of them, and a second one has the links. No row above the panels scrolls sideways.
- Template variables with all types of Grafana 13.4 except the scopes, also for rows and tabs, with ad hoc filters and kept choices ([Dashboard variables](specs/variables.md)).
- Repeated panels, rows and tabs, with the direction that is set in Grafana.
- Open a Grafana link that another app shares. The first address of a dashboard in the text wins. A profile has the link if the scheme, the host and the port are equal and the path starts with the path of its Grafana. If several paths fit, the longest one counts, for example `/grafana` before no path. The link can set the period, the time zone (`timezone`) and the variables. With `viewPanel`, or below `/d-solo/`, the panel opens in full screen, and its dashboard is the screen below. If several profiles have the server, a sheet asks for one. The profile becomes the active one only when the dashboard opens. Without a profile, the sheet offers to add one.
- A shared short link (`/goto/`) opens nothing, and a sheet says so. Grafana tells its target only with a redirect, and `core:auth` follows no redirect with a login. The address of a copy of a repeated panel has the values without the names of their variables, so such a link opens the dashboard.
- Times in the time zone of the panel, the dashboard or the phone, in this order. The start of the week and of the fiscal year come from the dashboard.
- The panel types of Grafana 13.4, except `live` and `debug` ([Panel types](specs/panel-types.md)). The log lines of Loki are a panel type too ([Loki logs](specs/loki-logs.md)).
- A panel type that is not supported shows a tile with the type name and the reason.
- Full-screen panel: pinch to zoom on the time axis, drag to move, a value cursor with the values of all series. The time below a finger stays below it (see [Panel types](specs/panel-types.md#horizontal-axis-and-tile)).
- In full screen, a tap on the title of a column sorts a table, and a sheet filters its rows. The choices end when the panel closes ([Panel types](specs/panel-types.md#order-and-filters-of-a-table)).
- Offline snapshot: the app keeps the last result of each starred dashboard. The app also queries the panels that were not on the screen. When the stack is not reachable, the app shows the snapshot with its age. A snapshot only has results of data sources that return metrics. See [the specification of the offline state](specs/offline.md). After the end of the session it shows none, because the user is not known.
- From a panel in full screen, open one of its queries in the query console, and its log lines in the log screen ([Loki logs](specs/loki-logs.md), section 6).
- The annotations of Grafana and the alert states of Prometheus on time series and state timeline panels. The user can add an annotation. See [annotations.md](specs/annotations.md).
- From the menu of a panel in full screen, share a chart as an image, and a table as an image or as CSV ([Panel types](specs/panel-types.md#image-and-csv-of-a-panel)).
- Units, decimals, thresholds, value mappings and legend names from the field configuration.

The app reads the classic JSON model from schema version 16 and the newer model with `elements` and a layout. For an older dashboard it says that the user has to save it one time in Grafana, which converts it.

### 6.2 Alerts

- List active alerts (`/api/v2/alerts`) with grouping by label.
- Filter by state (active, silenced, inhibited), severity, receiver and label matcher.
- Show the alerts of all profiles in one list.
- Alert detail: labels, annotations, start time, generator link, related silences.
- List, create, edit and expire silences (`/api/v2/silences`).
- Create a silence from an alert with the matchers filled in.
- Alertmanager status and cluster peers (`/api/v2/status`), as a part of the stack health (section 6.3).
- From an alert, open its rule expression in the query console, its generator link and the log lines with its labels.
- From the menu of an open alert, share it as text. The text has the name, the state, the start with the time zone, the labels and the annotations. An annotation that the page shows as a button is not in it, and neither is the generator link, because the page does not show their addresses. For kept data the text says from when it is.

#### Alerts of all profiles

With two or more profiles, the user can choose _All profiles_ in the profile selector of the alert list (section 5.2).

- The list has the name of each profile as a heading, in the order of the settings, and the groups of the profile below it. The tiles count the alerts of all profiles, and the filters and the grouping apply to all of them. The subtitle is the number of the profiles. Each heading has the number of the alerts that are visible.
- Each profile loads by itself, with its own login and its own kept answer. A profile that is signed out or has no Alertmanager says so next to its name, and a tap opens its page. Another error is below the name with a button to try again. The other profiles stay usable. The list only says that there are no alerts if it knows the answer of each profile that has an Alertmanager.
- An action goes to the Alertmanager of the alert, with the login, the silence rules and the confirmation limit of its profile. An action for a group is only for the alerts of the group in one profile.
- Two profiles can have an alert with the same labels and thus the same fingerprint. The key of a row and `AlertKey` have the ID of the profile. It is optional in `AlertKey`, so links and the state of an older version still open.
- `AlertListSettings` has the choice. It is a setting of the phone and not data of a profile. It stays after a restart and has no effect with one profile. `ListFeed` in `feature:alerts` reads the profiles through `OwnProfiles`.
- The names of the profiles need the space of the bar, so the silences and the history are entries of the menu if the bar has the selector. They open for the active profile, and so does the stack health.

#### Remote control

The operator must be able to act on an alert from the phone with minimum effort.

- **Acknowledge**: a short silence (default 30 minutes, set in the profile) for one alert or one alert group. The silence has the name of the user in Grafana as creator and a comment that starts with `ACK!`. Other operators see who acknowledged.
- **Silence**: fixed durations (1 hour, 4 hours, 1 day, until a time) and a comment. One step from the alert, no matcher editing necessary.
- **Extend and expire**: from the alert, the silence list and the notification of a silence that ends soon.
- Acknowledge and silence are available from each of these places:
  - the notification, without opening the app
  - a swipe on the alert row
  - the alert detail screen
  - the group header, for all alerts of the group
  - a selection in the list, for alerts that have no label in common
- Each action shows its result and has an undo. It expires a new silence, and it gives a silence that was extended or ended its old end again.
- A silence that matches more than a set number of alerts (default 10, set in the profile) needs a second confirmation (see section 10).
- An action without a network connection fails with a clear message. The app does not queue write actions.

Alertmanager has no acknowledge function of its own, so the acknowledgement is a silence by convention. A silence is an acknowledgement if its comment starts with `ACK!`. Two other tools have the same default:

- karma has the same function and writes the comment `ACK! This alert was acknowledged using karma on ...`. DragonEye and karma recognise the acknowledgements of each other.
- kthxbye extends each silence with this prefix while its alerts fire. If the user runs it, an acknowledgement from DragonEye also stays until the alert ends, and not only for the time of the profile.

The rules of the actions are in `core:alerts`, so the list, the detail and the notification behave in the same way:

- `SilenceDrafts` makes the draft of an acknowledgement, a silence or an extension. A draft for one alert has an equality matcher for each label, and it leaves out the other alerts that fire. A draft for a group has the labels that all its alerts have in common. If there is no such label, there is no draft, because the silence would match everything.
- `RemoteControl` saves a draft. First it counts the alerts that the draft matches. If there are more than the profile permits, it saves nothing and gives the number, and the screen asks the user. It counts again after the confirmation, and `ConfirmationGuard` decides if a tap is enough or if the user must unlock (section 10). If the alerts cannot be read, it saves nothing either.
- `RemoteControl.submitAll` saves a draft for each alert of a selection. One draft for all of them would only have their common labels, so it would also silence alerts that nobody selected. It counts the alerts of all drafts of a profile together and compares the number with the limit of this profile. If one profile is over its limit, it saves nothing, and one question with the number of all profiles is for the whole selection.
- A draft with all labels of an alert also matches an alert that has these labels and more. `SilenceDrafts` thus adds a matcher with an empty value, for example `zone=""`, for a label that only the other alert has. Alertmanager treats a missing label as an empty one, so this matcher leaves out each alert with the label. The rule is for each draft of one alert: from the list, the detail, the notification, the watch, the form and a selection. A `SilenceTarget` has the alert together with all firing alerts of the profile, also those that a filter hides, so no caller can make a draft without them. A label that leaves out several alerts is used first. An alert that the user selected too is not left out.
- The list, also for a selection, the detail, the notification and the watch read the alerts from the server before each new silence, so an old list or one from the phone is never the base of the comparison. If this fails, the action saves nothing, gives its usual error and can run again. The sheet compares with the list on the screen, and the action compares again. The question for many alerts has the number of the new list. In a selection, only the alerts of the profile whose list is missing fail, and they stay selected. The form compares one time, when it opens, and shows the matcher. The user can delete it there, and the app does not add it again.
- If a matcher cannot leave out another alert, the number in the sheet and in the message includes it. A notification and the watch cannot show the number before the write, so they save nothing, and the user confirms the action in the app.
- `SilenceChanges` counts each write of the list, the detail, the form and the assistant that the server has or can have. The visible lists of alerts and silences load again at once for each count.
- An extension and the undo keep the matchers with an empty value. An acknowledgement stays one, because only its comment decides this.
- Three limits stay. A silence for a group matches the shared labels, so it has no such matcher and is also for later alerts. An alert that starts later with the same labels and more is silenced, if it has none of the labels that are left out. Two alerts with the same labels cannot be separated.
- The servers of a selection get their writes at the same time, and each server gets them one after another. If the server refuses one silence, the next ones follow. After any other error, for example a lost connection, the rest of this profile fails without a request.
- The message about a selection has the number of the alerts that failed. They stay selected, and the undo expires each silence that was saved. If the undo fails for a part, it can run again for this part.
- A selection has only alerts that the list shows. An alert that ends or that a filter hides leaves it. If the server of a profile does not answer, its alerts stay. The selection is in the saved state of the screen, so it also survives the end of the process.
- An acknowledgement of a selection leaves out the alerts that are silenced already. _Silence_ applies to all of them.
- The matchers follow Alertmanager: `=`, `!=`, `=~` and `!~`, a regular expression must match the complete value, and a missing label is the same as an empty one.
- An extension keeps the ID of the silence, because only the end changes. If the matchers change, Alertmanager ends the old silence and gives a new ID. The undo of an action expires the ID that the action returned.
- The form for a silence sets the start of a new silence and of a pending one. Alertmanager would end an active silence with another start and create a new one, so its form has no start. Without a chosen time the silence starts when the user saves it, with the clock of the server. A duration counts from the start and follows it, and a chosen end stays. If a chosen start is over at the save, the form saves nothing and shows this at the field. The start that a pending silence already had is not checked, so the silence can begin while its form is open.
- A pending silence keeps its ID with another start in the future. With the start _Now_, Alertmanager ends it and gives a new ID. The undo restores the old start in both cases. If the changed silence is already active, `SilenceControl.restore` does not count it as the old one, except when the old start is over too.
- A silence template has a name, the matchers, a duration and a comment. It has no fixed end and no creator: the silence belongs to the user who saves it. The form of a silence opens with the content of the template and then does the same as for each other silence, with the check, the question and the undo. A template without a comment is permitted, because the form of the silence asks for it.
- The duration of a template is in whole minutes, at most ten years. A template that is made from a silence has the time from its start to its end, or the duration that the user chose in the form. The start of an active silence and a chosen end are thus not a part of a template.
- _New silence_ offers the templates in a sheet. Without a template it opens the empty form. The menu of a silence in the list and the menu of its form have _Save as template_. It opens the form of the template, because a template needs a name. A name belongs to one template of the profile. Another template with the same name is an error at the field and is not replaced.
- `SilenceTemplateStore` of `core:alerts` is the contract, and `FileSilenceTemplateStore` of `core:device` keeps the templates in the encrypted file `sealed/silence-templates`. A template is the work of its user, so it has the same ends as a saved query (section 6.3): it stays after a sign-out, only its user sees it, and it goes with the profile and with another Grafana URL. Both stores use `OwnedFile`, which gives a user only the own entries. The templates are only on the phone and in the [backup](specs/backup.md), because Alertmanager has no place for them.
- The creator is the display name of the user in Grafana, or the login name if there is none. `Sessions.userName` gives it for all three login methods. For a service account it is the name of the account.
- A write of `feature:silences` does not end with its screen. `SilenceWrites` runs it in a scope of the process, and the screen only waits for the result. If the screen is closed, a failure, a lost answer or a missing confirmation goes to `SilenceProblems`, and `LateSilenceNotice` of `app` shows it above all screens until the user closes it. A success gives no message, because the lists load again and show it. The write stops if another user signs in to its profile, because its next request would have the login of this user. It continues after a change to another profile, and the message then names the profile. Only the user who gave the order sees the message.
- The result of such a write is only in memory. If the process ends before the answer, the user gets no message. A saved order would need a second look at the server at the next start, and a lost answer does not say which silence to look for.
- Grafana refuses the write actions of a Viewer with 403. The app shows this as a missing permission and does not hide the actions, because it does not know the rules of the server.

#### Alert history

Alertmanager keeps no history. The relay stores each alert that it receives from the webhook, with the fired and resolved times.

- The app shows a timeline of fired and resolved alerts, with filters by label and time.
- The alert detail shows the earlier occurrences of the same alert.
- The relay keeps the history for a set number of days (default 30).
- Without a relay, the history screen says that it needs one (section 4.2).
- The app reads the history through the port `AlertHistory` of `core:alerts`, which `data:relay` implements. `data:relay` sends its requests with `RelayHttp` of `core:auth`, which only knows the token of the relay.

### 6.3 Query console

- PromQL editor with completion of metrics, labels, functions, keywords and durations (`/api/v1/label/*`, `/api/v1/labels`, `/api/v1/metadata`).
- Instant query as a table, range query as a graph. The period has the same picker as a dashboard.
- LogQL queries that give numbers, with the same table and graph ([LogQL charts](specs/logql-charts.md)). Two buttons change the language. A query for log lines opens in the log screen.
- Query history and saved queries, stored on the device.
- Targets (`/api/v1/targets`) and rules (`/api/v1/rules`) with health and last error.
- From a rule, open its expression in the console. From a firing rule, open its alerts. From an alert, open the expression of its rule. From a panel, open its query.

#### Completion

This is the completion for PromQL. The one for LogQL has the same frame and other places, see [LogQL charts](specs/logql-charts.md).

- The completion must know the place of the cursor in a query that is not complete. Grafana gets it from the parser of Prometheus for CodeMirror (`@prometheus-io/lezer-promql`), and its rules depend on how that parser repairs a broken query. The app thus has a port of the parser runtime (`@lezer/lr`) in `core:lezer`, and the tables of the grammar are data. A test compares the trees with those of the original parser.
- A new version of the grammar only needs new tables and new test trees, as long as the format of the tables stays the same.
- The places and the entries for each place follow the Prometheus plugin of Grafana 13.4. There are four differences:
  - The word that an entry replaces has all characters that a name can have, such as `:`. Grafana can leave a part of the old word in the query.
  - The entries that start with the word come before those that only contain it. In Grafana, the editor component filters the entries.
  - If the stack does not answer, the functions and keywords are still there, together with the error.
  - The search API of Prometheus is not used, because it is experimental and not enabled by default.
- The stack gives up to 1000 names for each request. If there are more, the word in the editor is a part of the request.
- After a half-written name, for example `up{jo`, the list has the names that start with it, also if the brackets are closed.
- The API for series is not used, because labels and values with a selector give the same information in a shorter answer.

#### Results

- The console runs a query as a dashboard with one panel. The step, `$__rate_interval`, the names of the series and the drawing are thus the same as on a dashboard, and there is no second client for query results.
- The answer of the Grafana API does not have the warnings of Prometheus in all cases, so the console does not promise them.

#### History and saved queries

- Each profile has its own queries, because another stack has other metrics.
- A query can name hosts, tenants and services, so the queries belong to the user of the profile. Another user does not see them, and without a session nobody does. Section 5.2 says the same for the open screens. The history goes at a sign-out, at the end of the session, with the profile and with another Grafana URL. A saved query is the work of its user, so it goes only with the profile and with another Grafana URL.
- The history has the last 100 queries, the newest one first. A query that runs again moves to the top. The same expression as a table and as a graph is two entries.
- Each entry has its language, PromQL or LogQL. An entry without a language is from an older version of the app and is PromQL. A PromQL entry opens in the console. A LogQL entry with the mode table or graph also opens there, and one without a mode opens in the log screen. The lists have both languages, also when the profile has no Loki data source (section 4.2). "Delete the history" deletes the entries of both languages, and its question says so.
- A saved query has a name. A second query with the same name replaces the first one. The order is the one of the names.
- The queries are not in the Android backup, like all files of the app that belong to a profile.

#### Links between the services

- A link is a value, and `app` connects the screens with callbacks, so no feature module knows another one.
- A link into the console is a `ConsoleQuery` with the expression, its language, the kind of the result and the period. For LogQL it can have the data source.
- Prometheus writes the expression of the rule into the address of an alert (`generatorURL`). The app reads it from there and does not need the rules. If another program made the alert, the link opens the rules with the name of the alert as the search text.
- From a rule to its alerts, the link has a matcher for the name and for each label of the rule without a template. The alert list opens above the rules with these matchers as its filter, so the filter of the alerts in the navigation bar stays as it was.
- From a panel, the link has the expression with the values of the variables, because the console does not know them. The macros of the data source, for example `$__rate_interval`, stay in it. A relative time range stays relative. A panel with its own time or a zoom gives a fixed one. A panel can have several queries, and the user then chooses one.

#### Stack health

One screen shows the state of the stack of the active profile:

- Grafana: version and health (`/api/health`).
- Prometheus: version, uptime, targets that are down, rules with evaluation errors, storage and configuration reload state.
- Alertmanager: version, uptime, cluster state, addresses of the cluster members, configuration reload state, failed notifications by integration in the last 24 hours.
- Relay: version, uptime, last webhook received, registered devices, background tasks that fail.

Each value is read on its own, so a service that does not answer does not hide the others. A part of the screen can be one of these:

| State          | Meaning                                                                                                             |
| -------------- | ------------------------------------------------------------------------------------------------------------------- |
| Known          | The value                                                                                                           |
| Not permitted  | The server refuses the role of the user. The screen shows its reason and no error                                   |
| Not configured | The profile has no Alertmanager or no relay                                                                         |
| Not available  | The service does not give the value, for example an older relay, or an Alertmanager that Prometheus does not scrape |
| Failed         | An error such as no connection                                                                                      |

`problems()` in `core:health` decides which parts are a problem, for example a target that is down or a failed reload. A part that is not known is not a problem.

The values come from these places. Admin, Editor and Viewer can read all of them on Grafana 13.4:

- Prometheus gives its version, start time, reload state and retention in `/api/v1/status/buildinfo` and `/api/v1/status/runtimeinfo`.
- The size of the storage is only in the metrics of Prometheus. The app reads `/metrics` through the data source proxy, so it also works if Prometheus does not scrape itself.
- The proxy refuses `/metrics` of Alertmanager for each role. The app asks Prometheus for these metrics instead, so Prometheus must scrape Alertmanager.
- The relay answers `GET /api/v1/status` with the token of a user. `RelayStatus` in `core:health` is the format, and the app and the relay both use it. The relay counts the devices of this user for each answer. An older relay does not give the number.

### 6.4 Push

#### Way of an alert

1. Alertmanager sends its webhook to the relay, and the relay sends a `PushMessage` to each device.
2. The app puts a refresh into the queue of WorkManager as expedited work, because Android stops a push receiver after some seconds. From then on the message survives the end of the process.
3. The work reads the alerts from Alertmanager through Grafana with the login of the profile, and `AlertNotifier` makes the notifications equal to them.

A `PushMessage` has the ID of the device and the fingerprints of the alerts that started or ended:

```json
{
  "device": "8d8ac610-566d-4ef0-9c22-186b2a5ed793",
  "firing": ["132905c2712edc7a"],
  "resolved": []
}
```

The two push services differ until the work is stored:

- Firebase calls the app on its own thread and lets Android stop the process after the call. `push:fcm` thus blocks this thread until the work is stored, for at most 15 seconds of the 20 that the SDK has.
- The connector of UnifiedPush 3.3.6 ends its broadcast before it calls the app, so a call that blocks keeps nothing alive. `push:unifiedpush` holds a wake lock until the work is stored. If Android ends the process in this moment, the message is lost. The notification then comes with the next message about the alert group, at the latest after the `repeat_interval` of Alertmanager. A receiver of the app in place of the connector would avoid this, but it would be exported and would have to check the sender itself.

It has at most 100 fingerprints, which stays below the 4096 bytes of Web Push. With more alerts it has `"isComplete": false`, and the app then accepts each alert that it did not show. FCM gets the same text in the data key `message`. Google can read it there, and a fingerprint is a hash of the labels.

#### Registration

- A device is one profile on one phone. The app creates a random ID for each relay, so two relays cannot see that they have the same phone.
- `PushRegistrar.sync` runs at the start of the process, once a day, after a login, after a new token of the relay and after a change of a profile or of the settings. Changes during a registration cause one more registration. It asks the relay for its `PushOffer`, chooses the push service and registers with it. `PushInbox` gives the new endpoint to the relay.
- The automatic choice is FCM if the flavor, the phone and the relay have it, and otherwise UnifiedPush. The user can choose one of them or turn the notifications of a profile off.
- FCM uses the Firebase installation ID (`fid`), which replaced the registration token in version 26 of the SDK. An app installation has one Firebase project. If two profiles have relays with different projects, only the first one can use FCM, and the other one needs UnifiedPush.
- UnifiedPush needs a distributor on the phone, for example ntfy. The user chooses it in the settings, also if there is only one (`PushDistributors`). Each app can say that it is a distributor. It cannot read the messages, but it can drop them, and it gives the address that the relay calls. Thus the choice _Automatic_ does not register at a distributor that the user did not choose.
- The profile leaves the relay before a logout, before it is deleted and before the app saves another token of the relay. The app waits for this for at most 5 seconds, because a relay that is down must not hold up the user. If the relay does not answer then, the push service or the relay ends the registration later, and a message for an unknown device has no effect.

#### Notifications

- One notification for each alert group, that is for the labels in `group_by`. Two receivers with the same group give one notification. The user can choose the receivers of a profile and set matchers that each alert must match. The relay gets the matchers with the registration, and the app applies them too.
- The notifications of a profile are one Android group with a summary of the app (`ProfileGroup`). A touch on the closed group opens all alerts of this profile. Without a summary of the app, Android puts the notifications of all profiles into one group, and a touch on it opens the app in the active profile.
- The summary has its own channel with a low importance, and it makes no sound. The importance is necessary. If three groups have fewer than three notifications each, Android 16 merges them and removes their summaries, but only if a summary and its notifications are both silent or both not silent. If the user makes all channels of three profiles silent, Android can thus still merge them. This also happens if the user turns the channel of the summary off.
- The summary goes with the last notification of its profile. SystemUI does this after a swipe or a touch. After a timeout Android removes only the notification, so each notification has a `deleteIntent`, and `NotificationGoneReceiver` removes the summary. Android also removes the notifications of a group together with its summary, and it answers with old data for a short time after a change. `PostedNotifications` thus adds its own changes of the last two seconds before it removes a summary.
- An alert is new if the app did not show its fingerprint with this start time. A silenced or ended alert leaves the notification, and the last one removes it. An alert is new again after its silence.
- A push shows only the alerts that Alertmanager sent to the relay, so a pending route or an inhibition works also on the phone. A repeated alert shows its notification again without a sound.
- `RefreshScope` says which alerts a refresh can show as new: everything, or the named ones. Polling, lost messages and an incomplete message use everything. An action uses no alert, and its undo the alerts of the notification.
- An alert of the scope that the refresh could not show waits in the state of the profile, and the next refresh adds it to its own scope. This happens after a failure, without the permission of Android, for a severity with the rule none, and while the alert is silenced or inhibited. It waits until the user saw it or it ended. More than 100 alerts after failures are everything.
- If the app cannot read the alerts after a push, for example because the login ended, it says that there is a new alert, with the rule of a critical one.
- The state on the phone has only hashes, fingerprints, the IDs of silences and times. It does not stay without a session (section 10).
- A silence that ends soon gets its own notification, see below. A silence that ended gets none, because Alertmanager sends the alert again.

There is one notification channel for each severity, so the user can change the sound in the system settings. The app decides for each alert:

| Severity       | Usual  | In the quiet hours |
| -------------- | ------ | ------------------ |
| Critical       | Sound  | Sound              |
| Warning, other | Sound  | Silent             |
| Info           | Silent | Silent             |

- The user can set each field to sound, silent or none. An alert with none waits, so it is in the next refresh after the quiet hours. The end of the quiet hours does not start a refresh.
- The quiet hours have a start, an end and the days on which they start. They use the clock of the place where the phone is. A period over midnight belongs to the day of its start.
- The rules apply on the phone and to all profiles. The relay does not know the rules and only applies the matchers of the profile.

#### Silence that ends soon

`SilenceNotifier` reads the silences of a profile and tells the user that one of them ends soon. It is not a part of `AlertNotifier`, because another attempt after a failed read of the silences must not repeat the sound of an alert.

- The user can turn it off and choose the lead time (5, 15, 30 or 60 minutes, 15 by default). By default only the silences count whose creator is the name of the user in Grafana. A setting adds the ones of all other people. A changed setting refreshes the silences of all profiles.
- A silence that is not longer than the lead time gives no notification, because the user just created it. The length is the time from the start to the end, so an extension can make a short silence count.
- Each silence has one notification. The state on the phone has its ID and its end, so another refresh does not show it again, also after the user removed it. Another end within the lead time only corrects a notification that is still there. A silence that is extended beyond the lead time, expired or over loses its notification.
- It makes a sound, and none in the quiet hours. A silence has no severity, so there is no rule for each severity. It has its own notification channel.

The silences are read at these moments:

- after each refresh of the alerts, from a push message or from polling
- after the app itself created, changed or expired a silence (`SilenceListener`)
- when the lead time of the next silence starts

The last one is a delayed work of WorkManager, one for each profile. It survives a restart of the phone, needs no permission and no receiver, and runs together with the work of other apps. Its delay only starts the work that reads the silences, which waits for a network and has 5 attempts. An alarm has no advantage. The notification needs a network anyway, because the phone does not store the content of a silence. An exact alarm needs its own permission, and an inexact one can be late too. In deep Doze the work can come minutes or hours late. A phone that comes back before the end shows the notification then, and after the end it shows nothing. A silence that another tool created is known only after the next refresh of the alerts, and without one there is no notification for it.

The notification has the matchers, the comment, and the creator if this is another person. Android counts down to the end and removes the notification then, so the app does no work for it. On the lock screen it has only its title and the countdown.

A silence of the user is a Live Update, because the platform guidance asks for something that the user started. A silence of another person is a usual notification. If the user turned the Live Updates of the app off, the notification is a usual one that a swipe removes. The style is `BigTextStyle` with the countdown of Android. `ProgressStyle` would need an update from the app for each step of its bar. The documentation of `MetricStyle` promises only its metrics in the open notification, and there the user must read which silence it is.

#### Actions

- Acknowledge and silence for one hour use `RemoteControl` and `SilenceDrafts` of `core:alerts`, so the rules are the same as on the alert screen. The action first reads the alerts again and changes only those of the notification that still fire. If only one of them fires, its silence is compared with all alerts of the profile, not only with those of the notification. If the silence needs a confirmation, or if it would also match an alert that no matcher can leave out, the app opens.
- Android puts up to three actions into one row and cuts a label without space. The labels are short for this reason, and a test lays them out with the template of Android at the width of a small phone.
- The notification of a silence has the actions to extend it by 1 hour or by 4 hours, and to end it. Only the length of an acknowledgement has a setting, so these are the two shortest ones of the silence list. An extension starts from the end that the silence has in Alertmanager at this moment, and it needs a confirmation in the app for more alerts than the profile permits. If the silence is over, the app does not bring it back, because another person can have ended it on purpose.
- After a write the notification has an action that takes it back. The app does not repeat a write that failed. A write that left the phone and has no answer is not a failure: its result is unknown, and the app says so. This includes the status 502 and 504. Grafana sends 502 when it cannot connect to Alertmanager and also when the connection broke after the write, so the app cannot tell these two apart.
- The app waits 8 seconds for the end of an action, because Android stops a receiver after 10. The change can exist then, so the notification says that the result is not known and only offers to open the app. The refresh then corrects the notification.
- On the lock screen, a write needs the unlock of the phone by default. The user can turn this off, but not while the app lock is on. The receiver checks the rule again when the action runs.
- The lock screen shows how many alerts fire for each severity, or that a silence ends, and no label, annotation or matcher. Android shows the whole notification there if the user permits sensitive content in the system settings.

#### Polling

A profile without a relay URL polls Alertmanager with WorkManager. The period is 15 minutes by default and at least, because WorkManager permits no shorter one. A profile with a relay URL never polls, also if the push does not work. The settings then show the reason (`PushProblem`), because a silent change to a slower way would hide the error.

## 7. Development environment

### 7.1 Files

```
flake.nix               inputs and outputs: packages, apps, checks, shells, the NixOS module
.envrc                  use flake
nix/android-sdk.nix     SDK composition (platform, build tools, emulator, system image)
nix/checks.nix          flake checks
nix/devshell.nix        Android SDK, JDK, Gradle, tools
nix/documented.nix      finds a code block of a page, for the tests of the relay
nix/duplication.nix     the jscpd scan of the hook and the check
nix/emulator.nix        the command that starts the emulator
nix/formatter.nix       treefmt
nix/git-hooks.nix       git-hooks.nix with prek
nix/java.nix            JDK, JRE and Gradle
nix/relay.nix           package of the relay, built with the lock nix/relay-deps.json
nix/relay-image.nix     container image of the relay
nix/relay-image-test.nix  test of the image in a virtual machine
nix/relay-module.nix    NixOS module of the relay
nix/relay-test.nix      test of the module in a virtual machine
nix/release-shell.nix   the shell of the jobs that sign and publish
nix/secrets.nix         the trufflehog scan of the hook and the check
nix/stack.nix           test stack
dev/stack/              configuration and fixtures for the test stack
scripts/                checks, release, test stack, end-to-end test, emulator, baseline profile, relay lock
scripts/tests/          tests of the scripts
AGENTS.md
cliff.toml
renovate.json
.github/workflows/      ci.yml and docs.yml
```

### 7.2 Development shell

`nix develop` or direnv gives:

- JDK, Gradle, Android SDK, platform tools, emulator and one system image.
- `ANDROID_HOME`, `ANDROID_SDK_ROOT` and the `aapt2` override for Gradle.
- ktlint, nixfmt, statix, deadnix, git-cliff.
- kotlin-language-server, for the KotlinSense plugin. Generated code (Hilt, serialization) shows false errors until Gradle has built the project one time.
- The git hooks, installed by the shell hook.

The pipeline has two more shells: `ci` without the emulator and the hooks, and `release` with only the tools that sign and publish.

### 7.3 Test stack

One command starts the complete stack:

```sh
nix run .#stack
```

It starts these processes with process-compose, with all state in `.dev/`:

| Service       | Purpose                                                   |
| ------------- | --------------------------------------------------------- |
| Authelia      | OIDC provider with a file user database and fixed users   |
| Caddy         | Reverse proxy, TLS with a local certificate, forward-auth |
| Grafana       | Provisioned data sources and sample dashboards            |
| Prometheus    | Scrapes itself and node_exporter, has sample alert rules  |
| Alertmanager  | Sends its webhook to the relay                            |
| Loki          | Known log lines, sent again at each start                 |
| node_exporter | Sample metrics                                            |
| Relay         | Alert history and push                                    |
| ntfy          | Push server for UnifiedPush                               |

Authelia needs HTTPS and a real domain name for its cookies. The host names of the stack are thus names below `127.0.0.1.sslip.io`, which lead to `127.0.0.1`, and Caddy makes the certificates.

The sample rules include one alert that always fires, so the alert screens always have data.

A test that needs an alert with a known start and end sends it to the API of Alertmanager, as Prometheus does (`StackAlert` in `testing:stack`). A Prometheus rule would add its evaluation interval to each test. The name of the alert is new for each test, so an earlier run has no effect.

The relay sends its messages to ntfy through Caddy, so it trusts the certificate authority of the stack and finds the host name in a file. A `stackTest` registers an endpoint, fires an alert and reads the message at ntfy. FCM needs a Google project, so no test of the stack covers it. The unit tests of its sender compare the request with the documentation of FCM HTTP v1.

The stack builds the relay from the checkout with Gradle before it starts, unless `DRAGONEYE_RELAY` names another installation (section 4.6). It generates the secret of the webhook and the shared token of the relay in `.dev/`.

A second command starts the emulator with the system image of the SDK:

```sh
nix run .#emulator
```

It creates the device in `.dev/avd` at the first start. The emulator needs KVM, and the command fails with a message if `/dev/kvm` is missing or not permitted. A cloud container often has no KVM, so the integration tests of the API clients run against the stack without the emulator. The command does not install the app and does not connect the device to the stack, because `scripts/e2e.sh` and `scripts/baseline-profile.sh` do this for their own device. The user documentation has the steps for a manual test.

### 7.4 Git hooks

git-hooks.nix makes these hooks, and prek runs them:

- `convco`: conventional commit messages.
- `trufflehog`: secret scan.
- `treefmt`: nixfmt, deadnix, statix, ktlint, prettier, shellcheck, shfmt, actionlint.
- `file-size`: source files stay at or under 400 lines.
- `jscpd`: duplicated code. The hook scans the complete tree as staged and fails on each clone, because a new file can repeat an old one. `scripts/on-staged-files.sh` gives it the files of the git index, so an untracked file or an unstaged edit does not change the result.
- `branch-name`: a branch is a type of a conventional commit and a short description, for example `feat/chart-zoom`. This hook runs before a push. The branches of Renovate, of Weblate and of the revert button of GitHub keep their names.

The shell hook of the development shell installs the hooks. direnv loads the shell through `.envrc`, so a contributor with direnv has the hooks after the first `cd` into the repository. A commit made without the hooks is not accepted in review.

### 7.5 Checks

`nix flake check` runs the checks that need no Gradle: formatting, file sizes, duplicated code, secrets, the Renovate configuration, the pipeline, the scripts, the relay and its container image in virtual machines (section 4.6) and the documentation. `gradle check` runs all checks of section 8. Section 7.6 has the pipeline.

`gradle check` does not run in the Nix sandbox. A lock of all Gradle dependencies for Nix must be generated again at each dependency update, and Renovate cannot do that. Gradle runs in the development shell, on a development machine and in the pipeline. Gradle dependency verification (`gradle/verification-metadata.xml`) is not used for the same reason. The rules for Renovate below reduce the risk of this.

Only the package of the relay has such a lock, because an operator installs it without the project. `nix/relay-deps.json` has the address and the SHA-256 checksum of each file that `:relay:installDist` downloads, which includes the Gradle plugins of `build-logic`. `scripts/update-relay-lock.sh` writes it. The price: an update of a library of the relay or of a plugin fails the flake check `relay` until a person runs the script and commits the lock. Renovate thus cannot merge such an update by itself. An update of a library that only the app uses does not change the lock.

- The updater of nixpkgs for Gradle gives the same package, but it records the downloads with a proxy of its own and does not work behind another one, for example in a cloud container.
- A derivation with one fixed output hash for all dependencies does not show which file changed, and its hash can change when Gradle changes its cache.
- A package that only unpacks the archive of a release cannot exist in the commit of this release, because the checksum of the archive is not known before the build.

Renovate runs weekly and groups its updates. It merges a group without a review when all checks are green, but only the group `libraries`:

| Group                                | Content                                                                                             | Merge       |
| ------------------------------------ | --------------------------------------------------------------------------------------------------- | ----------- |
| `libraries`                          | Minor and patch updates of the libraries of the app, the relay and the tests                        | By Renovate |
| `code that runs in the pipeline`     | GitHub actions, Gradle plugins, KSP processors, lint and detekt rules, libraries with their version | By a person |
| `dependencies with breaking changes` | Major updates, and minor updates of a 0.x library                                                   | By a person |
| `flake lock`                         | A refresh of all flake inputs                                                                       | By a person |

- An action can run in the job that has the signing key. A plugin, a processor or a flake input can change the APK that this job signs, and no test sees that. A person thus examines these updates.
- One line of the version catalog can have the version of a plugin and of a library. An update of the library would also update the plugin, so both are in the same group.
- An update is proposed at the earliest 7 days after its release, because a stolen package is mostly found within some days. An update without a release date waits, and the dependency dashboard of Renovate shows it. The refresh of `flake.lock` has no release date and no minimum age.
- Android Lint does not check for newer versions. Its checks ask the repositories at each run, so a new release of a library would break the build of an unchanged commit, and the correction would skip the 7 days.
- A security update does not wait for the 7 days or for the weekly run, and a person merges it.
- Automerge is off by default, so an update of a new type needs a review. The flake check `renovate` runs `renovate-config-validator --strict` and `scripts/check-renovate.sh`. The script fails if another rule has automerge, or if the catalog has a plugin, a processor or a linter that would merge by itself.
- A library that merges by itself is a part of the APK. The tests and the 7 days are the only protection against a stolen one. This is the price of the automerge.

### 7.6 Pipeline

The pipeline runs on GitHub Actions in the workflow `ci.yml`. The commit hooks, `nix flake check`, `gradle check` and `nix run .#stack-test` on a development machine are the first gate.

The triggers are pull requests, pushes to `main` and version tags, and the workflow can also be started manually. `.github/enable-triggers.patch` adds the first three to a workflow with only the manual start. It is applied, and reversing it turns the automatic start off. A trigger cannot read a repository variable, so the switch has to be a change of the file. The flake check `pipeline` accepts only these two states. If the triggers are off, it applies the patch to a copy and checks the result, so the patch cannot become outdated.

One workflow runs for all events. A later job does not start if an earlier job fails. The run of a tag has no tests, because `Release tag` refuses a commit that is not on `main`, and the run of `main` has the tests. It builds, signs and publishes.

The jobs download the libraries of Gradle from the mirror of Maven Central that Google hosts, through an init script on the runner, because Maven Central limits the requests of cloud machines. The repositories of the project do not change.

| Job             | Content                                                                                                                                                               | Runs on    |
| --------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------- | ---------- |
| Flake check     | `nix flake check`, and the name of the branch of a pull request                                                                                                       | Branches   |
| Release tag     | The tag is `versionName`, it is on `main`, the fingerprints of both keys and the section of the changelog are in the repository, the environment requires an approval | Tags only  |
| Gradle check    | `gradle check`: unit tests, screenshot tests, architecture tests, lint, coverage with the minimum. The Kover report and the change to `main`                          | Branches   |
| Test stack      | `nix run .#stack-test`, then the API integration tests against the same test stack                                                                                    | Branches   |
| Release build   | Release builds of both flavors and of the watch app, not signed, and the relay archive, each built two times and compared                                             | All events |
| End to end      | Both flavors on an emulator against the test stack                                                                                                                    | Branches   |
| Pipeline result | One result for all jobs above                                                                                                                                         | All events |
| Sign            | Signed APKs of both flavors and of the watch app, the F-Droid repository and checksums, after the approval                                                            | Tags only  |
| Release         | A build provenance attestation and a GitHub release with the signed files, the relay archive and the checksums                                                        | Tags only  |
| Relay image     | The container image of the relay for amd64 and arm64 in the GitHub registry, and its attestation                                                                      | Tags only  |
| Relay cache     | The package of the relay for x86_64 in the Gradient cache `dr460nf1r3`                                                                                                | Tags only  |
| Website         | The documentation and the F-Droid repository on GitHub Pages, through the workflow `docs.yml`                                                                         | Tags only  |

Rules for all jobs:

- `Pipeline result` is the only required check. GitHub counts a skipped job as passed, so this job names the jobs that may be skipped for each event and fails for all others. Renovate waits for all checks.
- No job and no step has `continue-on-error`, because GitHub then reports success to `Pipeline result` although a check failed. A step that only runs after a failure (`failure()` or `cancelled()`) can only upload files. A check with such a condition would never run in a job that passes. `scripts/check-pipeline.sh` refuses both. A step with `always()` is permitted, because its job still fails.
- The job names are stable. The flake check `pipeline` compares them with the table in the user documentation.
- `scripts/check-pipeline.sh` is the flake check `pipeline`. It reads each workflow and each composite action, and it has a list of the permitted files. A new file fails until somebody adds it to the list.
- Each action is pinned to a commit digest. The default permission is `contents: read`. The script has the permissions of each job that needs others, and only the jobs `Release` and `Relay image` and the job that deploys the website can write.
- Each checkout has `persist-credentials: false`, so the token of the job is not in `.git/config`.
- A shell script gets the values of GitHub through environment variables, because an expression in the script would become a part of it. No script traces its commands, because a trace prints secrets.
- A new push stops the run of a pull request. Nothing stops a run for `main` or for a tag, or a manual run. The event is a part of the concurrency group, so a manual run of a branch does not share the group of its pull request.
- All tools come from the flake. The shell `ci` has no emulator and no system image, because these need about 9 GiB and only the end-to-end job uses them.
- The coverage is a part of the Gradle job, because another job would have to run all tests again. The numbers of `main` are in the cache of GitHub Actions, so the comparison needs no more permissions.

Rules for the end-to-end job:

- The job runs for each event except a tag, also for a pull request, so a merge and the automerge of Renovate depend on a real run of the app. `Pipeline result` fails if the job was skipped for another event. A newer push to a pull request stops the run of the push before. A manual start on a branch never reaches the jobs `Sign`, `Release` and `Website`, which run for a tag only.
- The job checks the checksums of the APKs, the same as the job `Sign`, so the tested APKs are the ones of the release build. The run of a tag builds them again from the same commit, and the job `Release build` proves that two builds are equal.
- The emulator needs KVM. The public Linux runners have it. The job fails if KVM is missing, and it is never skipped.
- `scripts/e2e.sh` operates the app through its texts on the screen. It tests the APKs that a release signs, with a throwaway key that it makes for the run, because only these have passed through R8. There is thus no test build that trusts the CA of the test stack. The script installs the CA as a user certificate, and the profile permits it.
- The test stack runs on the runner. `adb reverse` forwards its port to the emulator, because the host names of the test stack are `127.0.0.1`.
- The test does the login with a password, a new start of the app, a dashboard, a query, an acknowledgement with its undo, a silence, the notification settings and a start in airplane mode, which shows the saved alerts. It does not test a push message, because the emulator has no distributor and no Firebase project. The login with OIDC is tested by the integration tests, because the script does not control the browser.
- The steps from the welcome page to the login find the elements by their test tags, which are in `SetupTags.kt`. A tag has the form `<screen>_<element>`. `MainActivity` shows the tags as resource IDs, so UI Automator finds them in each language, and the script scrolls to an element that is outside of the window. `ScriptedSetupTest` reads the steps of the script and of the baseline profile and does them in the real activity, in English and in German and in a low window. A changed screen thus fails in `check` and not first on `main`.
- The other steps find English texts, also in a dialog of Android. The script thus sets the language of the emulator to `en-US` and fails if the phone keeps another one.
- A failed run uploads the screen recording, the logcat output and the log of each process of the test stack. The tokens and secrets of the stack are not in these logs, because the script removes them.
- A step ends as soon as the app has crashed or its process has ended. The script then prints the exception and its causes from the output of logcat, without the stack trace.
- After each start of the app, the script waits until a tap can reach it. `dumpsys window` must show that the window `NotificationShade` exists and is not visible, and that the focused window belongs to the app. System UI draws the notifications and the lock screen in this window, over the whole screen, and hides it only after it has worked through its own events. A hidden shade is thus the sign that System UI has finished with the boot. If the window does not exist, System UI has not started.
- The script taps an element when two dumps in a row have it at the same place, because the layout can still move after Android has displayed the window.
- A tap must change the hierarchy that `uiautomator dump` prints. If three dumps after the tap are equal to the one before it, the tap did not arrive, and the script taps again, at most three times in total. It never repeats a tap after a change, because the second tap could operate another element. A field that has the focus already is not tapped. After it has typed a text, the script checks that the field shows it, and compares only the length for a password.
- A failed step also prints the tags and texts of the last dump in one line, without the tokens of the test stack and without the text of a password field.

Rules for release builds:

- R8 and resource shrinking are on. The APKs contain the baseline profiles of the libraries and the one of the app.
- `testing:baselineprofile` records the profile of the app, from the start to the first dashboard. `with-stack scripts/baseline-profile.sh` runs it on a connected device or on the emulator and writes the profile to `app/src/main/generated/baselineProfiles`. A person commits it, so a release build needs no device and stays equal. The build type of the recording, `nonMinifiedRelease`, has no R8, because the names that R8 gives are different in the next build. `BaselineProfileTest` fails if the profile is missing, has no code of the app or has such names.
- Two builds of one commit give equal files. The job `Release build` proves it with `scripts/check-reproducible.sh`, which builds the APKs and the relay archive a second time from a clone in another directory, without the build cache. The encrypted dependency list that AGP adds for Google Play is off, because nobody else can read it.

Rules for the jobs `Sign` and `Release`:

- The keys and the write permissions are in different jobs. `Sign` has the environment with the keys and only the permission `contents: read`. `Release` can write the release and the attestation, and has no access to the environment. `scripts/check-pipeline.sh` refuses a job that has both.
- `Release` gets the signed files as the artifact `signed-release`, and their checksums as outputs of `Sign`: one from `scripts/sign-release.sh`, and one from `scripts/build-fdroid-repo.sh`. `scripts/publish-release.sh --check-only` compares them before the attestation, so a replaced file gets no attestation, and the last step compares them again.
- A release starts from a tag that `scripts/release.sh` creates. The job `Release tag` refuses a tag that does not match `versionName` or that is not on `main`. The job `Sign` compares the tag with `versionName` again before it signs. The job `Release` refuses to publish if the tag on GitHub moved during the wait for the approval.
- The signing keystore and its password are secrets of a GitHub environment named `release`. Only the job `Sign` uses this environment, and the environment requires an approval. No job for a pull request can read these secrets.
- `scripts/sign-release.sh` signs the APKs of the job `Release build` with `apksigner`. Gradle has no signing configuration, so no plugin and no dependency of the build runs next to the key, and the released APKs of the phone have the content that the emulator tested. No test starts the release build of the watch app, because the pipeline has no watch. The script also refuses an APK with a wrong application ID, a wrong version or the wrong kind of device.
- Both jobs trust only `cache.nixos.org`. They do not use the action `setup-nix`, because the jobs that run Gradle plugins can write the Nix store cache of this action, and because the action trusts the binary cache of Chaotic-Nyx, which is only for jscpd. The jobs use the shell `release`, which has only the tools that sign and publish, and they are not a trusted user of Nix.
- The job `Release build` gives the SHA-256 checksums of its APKs and of the relay archive to the job `Sign` as a job output. Each job of a run can replace an artifact, but only the job itself can write its output. `scripts/sign-release.sh` refuses files with other checksums.
- GitHub gives the permissions to a job and not to a step. The job `Release` thus has the write permissions from its start, but only the last step gets the token in its environment, and the token is not written to the configuration of Git or Nix. An action could still request it. `scripts/check-pipeline.sh` thus has the list of all steps of both jobs, and a person examines each update of an action (section 7.5).
- The keystore is PKCS12, with one password and the alias `dragoneye`. It is written to a temporary file and deleted after the signing. No step prints a secret.
- The script checks each APK with `apksigner verify` and compares the certificate fingerprint with `.github/signing-certificate.sha256`. `scripts/check-fdroid-repo.sh` does the same for the index of the F-Droid repository with `.github/fdroid-certificate.sha256`. A wrong key fails the release.
- The release notes are the section of the version in `CHANGELOG.md`. `scripts/release.sh` writes it with git-cliff, unless the file already has a section for the version, and it does not change the sections of the versions before. The release has the three APKs, the relay archive, the F-Droid repository and a file with their SHA-256 checksums. The relay archive has no signature of its own. The attestation covers these six files, and `scripts/publish-release.sh` refuses to publish others.
- `versionCode` is calculated from `versionName`: major × 10000 + minor × 100 + patch. The version has one source, and a test proves the calculation. The number of commits or of the workflow run is not a part of it, so a build on any machine has the same `versionCode`. `scripts/release.sh` refuses a version that has no `versionCode` or that is not higher than the version before.
- `scripts/build-fdroid-repo.sh` makes the F-Droid repository with a second key. Its step gets only this key, and the signing step only the key of the APKs. [specs/update-channel.md](specs/update-channel.md) has the design of the repository and of the website.

Rules for the job `Relay image`:

- It runs after `Release`, so there is no image of a version without a release. It has no key and no environment, and it can write packages but not the repository.
- It builds the image itself, because the image is a pure function of the commit. Gradle and its plugins run in the sandbox of Nix, without a network and without the token. The job trusts only `cache.nixos.org`, the same as `Sign`. `Flake check` builds the same index for each branch, and `scripts/check-pipeline.sh` refuses a `Flake check` that does not build.
- Only the step that pushes gets the token. `scripts/publish-relay-image.sh` compares the digest in the registry with the one of the build, and moves the tag `latest` last. The attestation is for this digest.

Rules for the job `Relay cache`:

- It uploads one store path for each release, the output of `packages.relay`, which has about 24 MiB. The repository has no Gradient task and no Gradient worker, because a build on the Gradient server also stores the sources and the build inputs, such as Gradle with 133 MB, and does so for each push.
- `gradient cache upload` has the option `--no-closure`. The 12 other paths that the relay needs at run time have about 620 MiB, and `cache.nixos.org` has all of them.
- `scripts/publish-relay-cache.sh` refuses a store path that is not the relay of the tag. It pins the path, because the garbage collection of the server deletes an upload that no build of the server needs.
- The job runs after `Release`, so the cache has no version without a release. It has the same Nix settings as `Relay image`, and its only permission is `contents: read`.
- The API key of the cache is the secret `GRADIENT_TOKEN` of the environment `relay-cache`. Only the step that uploads gets it. The key should only have access to this cache. Somebody who has it could offer a changed relay that the cache signs, so the environment should only permit version tags.

If the signing key is lost, users cannot update the app and must install it again. A copy of the key must thus exist outside GitHub.

The automerge of Renovate depends on this pipeline. It runs for each pull request, so a Renovate pull request has the checks that prove it.

## 8. Code quality

### 8.1 Method

- A rule that is only written in `AGENTS.md` does not hold. When the same mistake occurs two times, a check makes it impossible: first by design, then by types, then by a lint rule or an architecture test.
- The message of each check names the correction.
- One command runs all checks of the Kotlin code: `gradle check` in the development shell. There is no Gradle wrapper. CI runs the same command. The git hooks run only the fast checks of section 7.4.
- There is no baseline file, so each check has zero findings.
- `AGENTS.md` stays under 150 lines. It is a map, not a manual.

### 8.2 Tools

| Layer           | Tool                                    | Setting                                                                                                                                                                          |
| --------------- | --------------------------------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Compiler        | Kotlin                                  | All warnings are errors. Explicit API mode in `core` and `data`.                                                                                                                 |
| Format          | ktlint                                  | No disabled rules. The hook formats automatically.                                                                                                                               |
| Static analysis | detekt 2, pinned version                | All rule sets on. Zero findings permitted.                                                                                                                                       |
| Compose         | compose-rules and Slack compose-lints   | All rules on                                                                                                                                                                     |
| Android         | Android Lint                            | `warningsAsErrors`, `checkAllWarnings`, but no checks for newer versions (section 7.5)                                                                                           |
| Architecture    | Konsist tests                           | The rules of section 8.4                                                                                                                                                         |
| Duplication     | jscpd                                   | Threshold 0. Kotlin, Bash, Nix, YAML, TOML, Markdown and the XML of Android. Each clone fails the hook and the flake check. `.jscpd.json` has the exceptions with their reasons. |
| Dependencies    | dependency-analysis plugin              | An unused or wrongly declared dependency fails the build                                                                                                                         |
| Coverage        | Kover                                   | Minimum line coverage of 70 %, except in the `testing` modules.                                                                                                                  |
| Custom rules    | Local detekt rule module (`lint-rules`) | The rules of section 8.3                                                                                                                                                         |

An exception to a rule is permitted only in the configuration file, with a comment that gives the reason. Known cases are Compose function names and numbers in previews.

### 8.3 Custom rules

The rules are in the module `lint-rules`. The general ones have the same purpose as the rules of the `kotlin-agent-guardrails` project, but no code of it.

| Rule                       | Forbids                                            | Correction in the message                    |
| -------------------------- | -------------------------------------------------- | -------------------------------------------- |
| `CommentInFunctionBody`    | A comment in a function body                       | Extract a named function                     |
| `SuppressionWithoutReason` | `@Suppress` without a reason and an expiry date    | Correct the finding, or give reason and date |
| `VagueClassName`           | `*Util`, `*Helper`, `*Manager`                     | Name the responsibility                      |
| `WallClockAccess`          | `Instant.now()`, `System.currentTimeMillis()`      | Inject a `Clock`                             |
| `ConsoleOutput`            | `println`, `System.out`, direct `android.util.Log` | Use the project logger                       |

Forbidden APIs, through the detekt rules `ForbiddenMethodCall`, `ForbiddenImport` and `ForbiddenComment`:

- `Thread.sleep`, `Handler.postDelayed`, `GlobalScope`, `runBlocking` outside tests.
- `collectAsState`, because it also collects while nobody sees the screen. The correction is `collectAsStateWithLifecycle`.
- `View.performHapticFeedback` and `Vibrator.vibrate`. The correction is `LocalHapticFeedback`, which a test can replace and which obeys the setting of the system.
- `TODO`, `HACK`, `FIXME` and `workaround` comments.

Rules for DragonEye:

| Rule                    | Forbids                                                                                                     | Correction in the message                                              |
| ----------------------- | ----------------------------------------------------------------------------------------------------------- | ---------------------------------------------------------------------- |
| `AllocationInDraw`      | `Path()`, `Stroke(`, a brush, a measured text or a new list in a drawing, also in the functions of its file | Make it with the layout or in `drawWithCache`                          |
| `HardcodedMotion`       | `tween(`, inline spring values and `animateItem()`                                                          | Use `MaterialTheme.motionScheme`, or `Modifier.itemMotion` for an item |
| `HardcodedColor`        | `Color(0x...)` outside the theme module                                                                     | Use a colour role                                                      |
| `HardcodedTextStyle`    | `fontSize` and `TextStyle(` outside the theme module                                                        | Use `MaterialTheme.typography`                                         |
| `HardcodedSpacing`      | A `dp` value in `padding`, `spacedBy`, `offset`, `Spacer` or an argument such as `contentPadding`           | Use the named role of `MaterialTheme.spacing`                          |
| `NotNullAssertion`      | `!!` outside tests                                                                                          | Use a safe call or a typed error                                       |
| `DeprecatedM3`          | `SegmentedButton`, `BottomAppBar`, `DropdownMenu`, `ExposedDropdownMenuBox`                                 | Use the Expressive replacement                                         |
| `UnsharedComponent`     | A component of Material outside `core:ui`, also `TopAppBarDefaults`, `BasicTextField`, `Dialog` or `Popup`  | Use the shared component, or add one to `core:ui`                      |
| `UnsharedWearComponent` | Any import of `androidx.wear.compose.material3` outside the package `wear.app.look`                         | Use a composable of `wear.app.look`, or add one there                  |
| `SidewaysScroll`        | `LazyRow`, `horizontalScroll` and `ScrollingChipRow` outside `core:ui`                                      | Use `ChipRow`, or a sheet with the choices below each other            |
| `TokenInLog`            | A token or `Authorization` value passed to the logger                                                       | Log the token state, not its value                                     |
| `RegexForAndroid`       | A regular expression that ICU, the engine of Android, refuses or reads in another way than the JVM          | Escape the brace, or write the class such as `[0-9]`                   |

`HardcodedSpacing` also finds the value in a calculation and behind a constant of the same file. It does not look at `size`, `heightIn`, `BorderStroke` and other sizes, and it permits `0.dp`. The parts of a chart whose size the ported calculations depend on are exempt in `config/detekt/detekt.yml`.

`UnsharedComponent` enforces that a component is shared as soon as a second place needs it. The shared component in `core:ui` sets the design, for example the title line of a page, the close button of a sheet or the centred icon of a row, and a feature cannot leave it out. The rule refuses each component of Material that it does not know, so a component of a later release is refused too. Only the parts that a component is made of are permitted everywhere: `Text`, `Icon`, `IconButton`, `Surface`, `Scaffold`, `SnackbarHost`, the dividers and the progress indicators.

The option `exceptions` in `config/detekt/detekt.yml` names each direct use that is left, with the issue that removes it or with the reason why only one place needs it. Two entries for the same component mean that it needs a shared one. A `Surface` that looks like a card is not found, because the rule reads only the imports. For the same reason, the rules for components do not find a full name in the code. The layout of the shared components has its own tests and reference images, because no rule can see if a layout is good.

`UnsharedWearComponent` is the same for the watch, whose screens do not use `core:ui`. It has no list of names, so it also refuses a component of a later version of the library.

The panels of `config/detekt/detekt.yml` can scroll sideways, because a table and a line of a log lose their meaning if they wrap.

`RegexForAndroid` is a rule and not a test, because a test cannot see the mistake. Robolectric uses `java.util.regex` of the JVM, and ICU4J has no regular expressions. The [reference of `Pattern`](https://developer.android.com/reference/java/util/regex/Pattern) and the [documentation of ICU](https://unicode-org.github.io/icu/userguide/strings/regexp.html) have the differences. The rule reads each pattern of `Regex`, `toRegex`, `toPattern` and `Pattern.compile`:

- `{`, `}`, `[` and `]` need a backslash if they are characters, also in a set. ICU refuses a `}` outside a set that is not escaped. It does not need the backslash in each other place, but one rule for all places is easier to follow. A set in a set, `&&`, `--` and `[:` are refused, because ICU has more operators for sets.
- `\d`, `\w`, `\s`, `\b`, `\h` and classes such as `\p{Alpha}` are refused. Android always reads them with Unicode, and the JVM reads them with ASCII, except for `\h`. A pattern that accepts `٣` as a digit passes each test and then fails in `toDouble` on a device. Write `[0-9]` or `[A-Za-z0-9_]`, or a general category such as `\p{L}` where other languages count.
- A look-behind without a limit, a second quantifier such as `a{2}{3}`, a quantifier of a position, a reference to a group that does not exist, and the flags `CANON_EQ`, `UNICODE_CHARACTER_CLASS` and `(?U)` are refused.
- `(?i)` and `CASE_INSENSITIVE` are refused. `RegexOption.IGNORE_CASE` has the same meaning on both engines.
- A part of a pattern that is not a constant of the same file can come from a server. The code must catch `PatternSyntaxException`, or put the text into `Regex.escape`. The rule checks the constant parts, and it accepts the `pattern` of another `Regex`, which has its own finding.

The rule does not find two differences. On Android `.` does not match a vertical tab or a form feed, and `$` matches before one at the end. No pattern of the project needs these characters.

The relay is not exempt, although it only runs on the JVM. It must accept the same texts as the app, and code moves between the relay and the shared modules. Tests, build scripts, `build-logic` and `lint-rules` are exempt, because the app never loads them.

Limits:

- A source file has 400 lines maximum.
- A function has 60 lines maximum. Composables have the same limit.
- Cyclomatic complexity is 12 maximum.
- A function has six parameters maximum. Composables are exempt, because hoisted state needs parameters.
- Exceptions are not swallowed. `catch (e: Exception)` is not permitted outside the module border functions.
- A swallowed `CancellationException` is an error.

### 8.4 Architecture tests

- A `feature` module does not depend on another `feature` module.
- A `feature` module does not use `FlowRow`. `ChipRow` of `core:ui` has equal gaps.
- Only `AddressHost` of `core:ui` opens an address. The exceptions are the browser step of the login and the update notification, which opens the release page without the app.
- Each `ChoiceSheet` gives its function for closing to a page, and no file with a page of a sheet uses a state that fills the screen (section 5.2).
- A file with a `NoticeCard` or a severity container does not use `OutlinedButton`. `NoticeButton` of `core:ui` has enough contrast there.
- The package of a file starts with the path of its module, because the import rules find a module by its package.
- A `data` module does not depend on Compose or on a `feature` module.
- `core:model` depends on no Android class.
- A `feature` module except `feature:settings` does not read `ProfileStore`. `OwnProfile` of `core:model` gives it the profile (section 5.2).
- A ViewModel does not hold a `Context`, a `View` or a composable type.
- Only `core:auth` reads or writes tokens, and it has no public token. `data:assistant` can write the header `Authorization`, because a model server gets the key of the user there. Only `core:auth` and `core:device` use the encrypted storage.
- Only `data` modules and `core:auth` use the HTTP client.
- `testing:stack` is exempt from the two rules above, because its login must not depend on the login that it tests. `relay` is exempt too, because it is a service that checks its own secrets and asks Alertmanager directly.
- No worker and no entry point of Hilt uses `RemoteControl` or `SilenceControl`, so no write waits for a connection.
- Only `data:github` knows the API of GitHub, and it makes its own HTTP client. No client of a profile can thus reach the update check.
- `data:assistant` does not use `core:auth` and makes its own HTTP client. Only `core:assistant`, `data:assistant`, `core:device` and `feature:assistant` name an `ApiKey`.
- A module uses only the modules that the graph in section 4.3 permits, and the graph has each module. An edge that no import and no build script uses fails.
- Only `relay` uses Ktor and JDBC.
- Only `push:fcm`, `wear:phone` and `wear:watch` use a library of Firebase or Google Play services. Only `fullImplementation` in `app` names the first two, and only the watch app `wear:app` names the last one. The Gradle tasks `checkFossDebugIsGoogleFree` and `checkFossReleaseIsGoogleFree` are a part of `check` and read the resolved libraries, so they also find one that another library brings.
- No module that `wear:app` contains is `core:auth`, `core:device` or a `data` module, no `wear` module uses a network client, and the watch app does not ask for the permission `INTERNET`. Only `core:wear` has the format and the paths of the messages. Of the `wear` modules, `app` has only `wear:phone`, and only in `full`.
- The app does not depend on a `testing` module.
- The packages `math` and `format` of `core:chart` use neither Compose nor Android.
- Each ViewModel and each parser has a test file.
- Each destination of the navigation shows a composable with the suffix `Screen`.
- Each screen composable of a feature, of `app` and of `wear:app` has a preview and a screenshot test.
- Each sheet and each dialog that is not private has a screenshot test of itself or of its content. It is found by the suffix `Sheet` or `Dialog` or by the window that it opens. It needs no preview, because the preview of Android Studio does not draw a window. A private composable belongs to the one that calls it, and `core:ui` and `core:chart` show their shared parts in images of their own. `architecture-tests/screens-without-image` has the exceptions, each with a reason and a date after which it fails.
- A class has no public mutable flow. A public function of `core` and `data` has no `@Throws` and returns no `kotlin.Result`.
- The app has a baseline profile of its own (section 7.6).
- `NOTICE.md` lists each ported file under its licence (section 9.5).
- A test waits with `waitFor` of `testing:screens`, not with `waitUntil` of Compose (section 9.1).
- Each image that a page of the documentation links is dark and has the surfaces of the DragonEye scheme. The test names the images that have other surfaces: the widgets and the watch (section 9.3).
- The main colours of the DragonEye theme are the ones of the documentation in `docs/src/styles/colors.css`.
- Each exception of `UnsharedComponent` is necessary: the file exists and still imports the component.
- No two drawables have the same content. An icon of two modules is in `core:ui`, or in `core:look` if the watch shows it.
- Each store with data of a profile is a `ProfileData` in the set of the app (section 4.7).
- Each file of `SettingsFiles` and each file that a class opens through `SealedStorage` has a part in the backup or a reason why not ([specs/backup.md](specs/backup.md)).
- Only `jsonIn` of `core:model` reads JSON of any form, because it has the limits for a text of a server. `relay` and `testing:stack` are exempt.
- The log screen and the row of a log line show a text of the server through `visibleName` or `visibleQuery` of `core:model`, which limit it and show hidden signs.
- The relay compares its secrets in constant time (section 4.6).
- Each text is in German, each translation fits its original, and Weblate finds each file with a text (section 5.3).
- `lint.xml` and `wear/phone/lint.xml` have only the exceptions that the test names.

### 8.5 Risks

- detekt 2 is an alpha version. Its rule names and configuration keys can change. The version is pinned and an update is a separate commit.
- `TokenInLog` and the rule for token access also match names, such as `accessToken` or the text `"Authorization"`. A token in a variable with another name is not found.
- The custom rules match names, not resolved types. A rule can thus miss an aliased import.

## 9. Test strategy

| Level       | Tool                            | Target                                                    |
| ----------- | ------------------------------- | --------------------------------------------------------- |
| Unit        | JUnit, Turbine, MockWebServer   | Parsers, variable interpolation, view models              |
| Integration | JUnit against the test stack    | API clients, OIDC flow with a scripted login              |
| Screenshot  | Roborazzi with Robolectric      | Panels, light and dark, compact and expanded              |
| End to end  | Emulator against the test stack | Login, dashboard, query, silence, start without a network |

### 9.1 Rules

- Work is test-driven. The test exists before the code and fails first for the correct reason.
- Code is never accepted as proof that something works. Proof is a test that ran, with its output. This applies also to configuration, Nix files and the test stack.
- Coverage stays high, but a test must have value. A test has value when it can fail for a defect that a user or an operator can meet.
- No tests that only repeat the code: getters, data class fields, constants, mocks that return what the test gave them.
- A defect gets a test that reproduces it before the correction.
- A fake can differ from the real implementation. If a contract has rules that its types do not show, its tests are an abstract class in `testing:fakes`, and the fake and the real implementation both run them.
- The images do not depend on the speed of the computer. Robolectric 4.18 gives a frame a time up to 15 ms before the last one if the content is composed fast, and the renderer drops such a frame, so the image is transparent. `testing:screens` has a shadow which draws each frame, and its `robolectric.properties` applies the shadow in each module that depends on it. `DrawnFrameTest` in `core:ui` proves the shadow. If an update of Robolectric corrects this, the test also passes without the shadow, which can then be removed.
- A test does not depend on the speed of the disk. With Robolectric the test runs on the main thread, and `waitUntil` of Compose only sleeps between two looks. If its condition does not look at the screen, the main thread stands still and the answer of a slow write never arrives. `waitFor` of `testing:screens` lets the main thread run before each look.
- A user-visible feature is done only when it has tests at the unit level and one higher level, and when its screenshots are examined.
- A test is not skipped, disabled or weakened to make a check pass.

### 9.2 Reviews

Work from a subagent or a contributor is accepted only when all of these are true. If one is false, the work goes back.

- The reviewer ran the tests and read each changed file.
- The work obeys sections 4.5 and 8, without new exceptions.
- Each module has one responsibility, and no code is duplicated across modules.
- The change contains only what the task needs.
- Code that is ported from another project names its origin in its KDoc (section 9.5).

### 9.3 Documentation

- User documentation is an Astro project with Starlight in `docs/`. The pages are in `docs/src/content/docs/`, and `docs/sidebar.mjs` lists each page.
- A page links to the file of another page, for example `alerts.md`, because this link also works on GitHub. `docs/plugins/page-links.mjs` turns it into the address on the website.
- A user-visible feature is not done without a user docs page. The page describes what the feature does, how to use it, its limits and what to do when it fails.
- The docs describe only what exists. A planned feature has no page.
- Before an agent writes or edits documentation prose, it must invoke the `technical-voice:technical-voice` skill. This applies to `README.md`, `AGENTS.md` and all files in `docs/`.
- A page about a feature with a screen shows at least one image of this screen, in the dark theme with the colours of DragonEye and with the width of a phone. A page has a light or a wide image only where its text is about that. An image is next to the text that it explains, and not in a gallery at the end of the page. The alt text says what the image shows. Pages about the setup of a server or of the development environment need no image.
- An image of the docs is a reference image of a screenshot test, so it always shows the screen as it is. `docs/src/content/docs/images/<page>/` has relative symbolic links to the files in `src/test/screenshots/` of the modules, and the build copies the files into the website. An image is never made by hand and never copied. If no test records the state that a page needs, the scene is added to the screenshot test of the feature.
- The test of such an image has the annotation `@DocumentationImage` of `testing:screens`, which gives it the colours of DragonEye, and qualifiers for the night, for example `PHONE_DARK`. If a test has a light and a dark image of the same state, the page links the dark one. All other images keep the colours of the wallpaper, and each module keeps at least one light image. The widgets have the colours of the wallpaper in the documentation too, and the watch has a theme of its own.
- `docs/src/styles/images.css` limits the width of the images. The name of a link to a wide image ends in `-wide.png`.
- A flake check builds the website. A link to a page or a heading that does not exist fails the check. Nix gets the npm packages with the checksums of `docs/package-lock.json`, so an update needs no other lock. The check also runs `scripts/check-docs-images.sh`, which fails if the sidebar does not have a page, if a page has no image, if an image has no alt text, or if an image is not a link to an existing reference image. `docs/pages-without-image` lists the pages that need no image, each with its reason. A new page thus needs an image by default. `scripts/check-install-page.sh` compares the page "Install and update" with the key and the address of the F-Droid repository and with the names of the APKs.

### 9.4 Skills

An agent must invoke the matching skill with the Skill tool before it starts the work. A skill that was loaded earlier in the same session counts.

| Work                                                                | Skill                                        |
| ------------------------------------------------------------------- | -------------------------------------------- |
| A screen, a composable, a theme, motion, or any other Android UI    | `mobile-design-skills:mobile-design-android` |
| Kotlin code for the app or the relay                                | `kotlinsense:kotlin-android-patterns`        |
| An error or warning from the Kotlin language server or the compiler | `kotlinsense:kotlin-diagnostics`             |
| Documentation prose (see section 9.3)                               | `technical-voice:technical-voice`            |

- Where a skill and this specification disagree, the specification wins. The agent reports the conflict.
- A subagent does not inherit the skills of the agent that started it. The brief of each subagent names the skills that it must invoke.
- The report of a subagent names the skills that it invoked. A report without this is not accepted.

### 9.5 Grafana as the reference

The app must behave like Grafana. Chart math, drawing logic, value formats, variables and the supported panel options are thus not designed from scratch. The source of the Grafana version of the test stack and of uPlot is the reference.

- Grafana and uPlot code can be ported to Kotlin. A ported declaration names its origin and the licence of the origin in its KDoc, and `NOTICE.md` lists the ported files. The upstream tests are ported with the code.
- The files that were written for DragonEye are under the GPL-3.0-or-later.
- Grafana has two licences: Apache-2.0 for `packages/grafana-data`, `packages/grafana-ui`, `packages/grafana-runtime` and `kinds`, and AGPL-3.0-only for all other code. uPlot is MIT. A file with code that is ported from an AGPL part stays under AGPL-3.0-only, and such code is kept in files of its own. The app as a whole is thus distributed under the terms of the AGPL-3.0.
- For each panel type, the user documentation lists the Grafana options that the app supports. An option that changes the meaning of a value is not dropped silently.
- `NOTICE.md` also lists each drawable: an icon with its licence, or a drawing of this project. The architecture test compares both lists with the files.
- `NoticeTest` compares the origin lines with `NOTICE.md`, so it finds a file that has only one of the two. It does not find a ported file without both, by decision. The origin line is the only mark of ported code in this repository. The name of a source file of Grafana or of a library in a comment is no such mark, because it also stands where the code only follows a documented behaviour or takes numbers for a test, for example in `GrafanaReference.kt` and `CanvasLineTest.kt`. A comparison with the source of Grafana would need that source in the build, and a port to Kotlin has almost no line in common with its TypeScript source. The review of a port thus checks that the KDoc names the origin (section 9.2).
- The look stays Material 3 Expressive. Grafana is the reference for what a value means and where a line goes, not for style.

## 10. Security

- Tokens and passwords are encrypted at rest with an Android Keystore key. They are not written to logs.
- The query history and the saved queries are encrypted with the same key, in the file `sealed/queries`, because a query can have host names, label values and tenant names. The first start after an update moves the plain file `settings/queries.json` of an older version into it and deletes the plain one. If the Keystore does not answer, the plain file stays, and the next start tries again. The silence templates are encrypted in the same way in the file `sealed/silence-templates`, because their matchers can name hosts and services.
- The dashboards that the user opened last are encrypted too, in the file `sealed/recent`, because the UID of a provisioned dashboard is often a readable name, for example of a customer or of a host.
- The connections of the assistant with their keys and the choice of each profile are encrypted with the same key, in the file `sealed/assistant`. The connections belong to the phone, so they stay after a sign-out and after the removal of a profile. The settings show each connection, and the user can delete it there.
- The [investigations](specs/alert-investigation.md) of new alerts are encrypted with the same key, in the file `sealed/investigations`, because they have the labels of the alerts and sentences of the model.
- The journal of a restore has the old settings, and thus the keys of the models. It is encrypted with the same key.
- Android makes no backup of the app and copies none of its files to a new phone, because the app stores credentials and the key of the encrypted files never leaves the phone.
- The user can write a backup with the logins to a file. It is encrypted with a password by default, and the app asks again before it writes one without a password. With the app lock on, a backup and a restore need an unlock. [specs/backup.md](specs/backup.md) has the format.
- The app does not check the signature of the ID token. It comes directly from the token endpoint over TLS, for which OIDC Core permits this. The app checks the issuer, the audience, the nonce and the expiry time.
- A sign-out, the removal of a profile and another Grafana URL delete the data of the profile, with each login method. Section 4.7 has the stores and their contract. This includes the snapshots, the query log, the results in memory and the notifications that the user can see.
- A session that ends by itself keeps the snapshots, because the same user usually signs in again. Until then the app does not read them and writes no new ones. If another user signs in, the app deletes them. Section 6.3 says when the queries go.
- The values of the widgets are not encrypted, so they do not stay after the end of a session. The same ends remove the alerts of the profile from a watch. A sign-out also removes the dashboards of the profile from the app shortcuts. A shortcut that the user pinned stays, because Android does not let an app remove it.
- The notifications of a profile and their stored state belong to one user of one Grafana. A sign-out, the end of the session, another Grafana URL and the removal of a profile cancel the notifications of the alerts and the silences, also a Live Update and the result of an action, and delete the group keys, the fingerprints, the IDs of the silences and the times. If alerts still waited for a refresh, or if the user saw some when the session ended, the app only keeps that there were some, and the next refresh shows all alerts. The choices of the user for the profile stay: the push service, the receivers, the matchers, the polling period and the settings of the channels. They go with the profile. The quiet hours and the rules of the severities apply to all profiles and always stay. The registration at the relay ends as in section 6.4, so not at the end of a session. A push can thus still say that there is an alert which the app cannot read. This notification names no alert, and the end of a session keeps it.
- HTTPS only. No build of the app permits cleartext, also not a debug build, because the test stack has TLS.
- User-installed certificate authorities are trusted only when the user enables this in the profile.
- A push message is a wake-up message. It has only the fingerprints of the changed alerts, and no labels or annotations, so FCM and a UnifiedPush distributor do not see alert content. For UnifiedPush it is also encrypted for the phone. The app then gets the alerts from Alertmanager with its own token and builds the notification.
- The credential of Grafana goes only to the Grafana URL of the profile, with the exception of the user info endpoint in step 6 of section 4.1, and the token of the relay only to its relay URL. If both URLs have the same host and port, the app sends no request to either.
- The update check is the only request to a third party that no profile configures. It is off until the user turns it on, and it contains nothing about the user, the phone or the installed version. The app has no permission to install a package. [specs/update-channel.md](specs/update-channel.md) has the design.
- The app holds no key that can send a push message. The service account key of FCM is only on the relay.
- The relay accepts the Alertmanager webhook only with a shared secret, and the history and the devices only with the token of a user (section 4.6). The webhook secret and a shared token must be different.
- The operator of the relay limits which alerts a user gets. A user can only remove alerts from this and never add one. This does not limit what the user can read in Grafana.
- The log of the relay has only the ID of a user. It never has a name, a group, a token, a hash or a matcher. This also applies to an error at its start, which gives the position in the file instead.
- App lock: optional biometric or device credential lock when the app opens. Offline snapshots are not shown before unlock. Turning the lock off needs an unlock through `DeviceUnlock`, because it would otherwise also remove the write confirmation below.
- Sharing: a chart, a table or an alert leaves the app only after the user chose _Share_ and then an app in the share sheet of Android. `rememberSharing` of `core:ui` does this for all of them. The content has no token, no address of a server that the screen does not show, no data link and no generator link. The user sees the title, the labels and the annotations on the screen, so an address in one of them is shared too.
- A shared file is in the folder `shared` of the cache, which is the only folder that the `FileProvider` knows. The provider is not exported. The receiver gets the permission to read one file with the intent and no permission to write. Each file has a folder with a random name, so an address does not lead to another file. The file is not encrypted, because the receiver must read it. `CachedShares` deletes it after one hour, because an upload can wait for a network or for the user. It looks for old files with a timer, before each new file and at the start of the app. The timer stands still while the phone sleeps, so a file can stay longer if nobody uses the phone. Each end of section 4.7 deletes the files at once.
- With the app lock on, only the unlocked app can share. A locked app shows no screen, so it has no menu. A request to share ends when the app leaves the screen, so an image that is ready after that opens nothing above the lock.
- Write confirmation: a silence that matches more than a set number of alerts (default 10) needs a second confirmation. With the app lock on, this confirmation needs a biometric or the device credential. A higher number in a profile then needs it as well, because it would otherwise be a way around the confirmation. `ConfirmationGuard` of `core:alerts` decides this for all features and asks through the port `DeviceUnlock` of `core:model`. `PromptedUnlock` of `core:device` implements the port with the prompt that `app` attaches while the unlocked app is on the screen. Without an attached prompt it refuses, and `RemoteControl` without a guard accepts no confirmation. The undo of an action needs no unlock, because it only restores what was there before.
- Any app and any web page can open the redirect address of the login. A login that runs ignores a redirect with another state or issuer, and without a running login the app refuses it.
- Any app can share a text with this app, so the text only opens a screen and changes no data. The app reads at most 20,000 characters and 20 addresses of it. It uses an address only if a profile has its server, and it takes only the UID, the panel, the period, the time zone and the variables from it. The requests then go to the Grafana URL of the profile, so no text can send one to another server.
- Notification actions that write (acknowledge, silence, extend, end) work on the lock screen only if the user enables this and the app lock is off. The lock screen shows no label of an alert.
- The home screen and the lock screen can show how many alerts fire, by severity, also with the app lock on. The name, the labels and the annotations of an alert never leave the app for a widget, the tile or a shortcut.
- With the app lock on, or on the lock screen, the alerts widget does not show the name of its profile. With the app lock on, the stat widget and the chart widget show no value, the app does not read or keep one, and the shortcuts of the dashboards are removed. A shortcut that the user pinned stays with the label _Dashboard_, because an app cannot remove it.
- The file of the widgets has the IDs of the profiles and dashboards, the counts, the title and the values of the chosen panels, the numbers and the labels of the chosen charts, and the values of their variables that the user chose. A chart has no query, no link and no text of an error there. A chart with more than 100,000 values and times is not stored, because each change writes the whole file, and its widget shows an error. It has no credential, and it is not encrypted. It never has a part of a log line (section 9 of [Loki logs](specs/loki-logs.md)) or a span of a trace (section 10 of [Panel types](specs/panel-types.md)).
