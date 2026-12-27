# Relay for more than one user: research

Marks: **run** (executed here, with output), **read** (source or document at the named version), **assumed**.
Date: 27 December 2026. Scratch files: `/tmp/claude-0/s/775010713321/scratchpad/ru/`. Nothing in the repository was changed.

**Change of scope by the owner:** the follow-up builds only the relay token per user. OIDC at the relay waits for a
released Authelia version with the correction (section 12 of the draft). The findings about OIDC below stay for that later
follow-up. In part B, the work packages 4 and 5, the OIDC parts of package 7, `ProviderLogin`, `ProviderKeys`, the changes
of `core:auth` and the changes of Authelia and Grafana in the test stack are not a part of this follow-up. The migration
of the revised draft also ran in SQLite (**run**): 100 devices stay equal, and a later migration can add `issuer` and
`subject` with a unique index and a third kind of login.

## Findings that need attention

1. **Per-device matchers do not exist today** (read). The task says that they exist and stay. `Device`, `PushEndpoint`,
   `PushRoutes` and `AlertFanOut` have none, spec 6.4 says "The relay sends all alerts and does not know the rules", and the
   phone filters only by receiver (`ProfileNotifications.receivers`). Only `HistoryQuery` has matchers. The draft adds them.
2. **Released Authelia 4.39.28 cannot serve Grafana and the relay from one login when Grafana gets the access token** (run).
   A refresh with one `resource` narrows the refresh token for good. It works when Grafana gets the ID token (run).
3. **The correction exists but is not released** (read). It is in `authelia.com/provider/oauth2` 0.4.0 and later. The main
   branch of Authelia has 0.4.8, and the latest release 4.39.28 has 0.3.2.
4. Of the other providers that were read, none supports this flow. Their users need the relay token per user.

## A) Reference sources

- RFC 8707, 9068, 9728, 9700, 8725. Read: 8707 section 2.2 says that a refresh token "is bound to the full original grant"
  after a narrowed code exchange, so finding 2 is a defect and not a rule. 9068 section 4 has the checks, and section 6 says
  that a client must not inspect an access token. The draft departs from the last point and gives the reason.
- `authelia/authelia` 4.39.28, Apache-2.0: behaviour and configuration. The nixpkgs of the flake has this version, with
  Grafana 13.4.0 and Alertmanager 0.35.1 (run, `nix eval`).
- `authelia.com/provider/oauth2` 0.3.2 and 0.4.8, Apache-2.0: `access_request.go`, basis of the patch of the test stack.
- `grafana/grafana` 13.4.0, AGPL-3.0: `pkg/services/auth/jwt/validation.go`. An `aud` list in `expect_claims` means "one of
  them" (read). Nothing is ported.
- `com.nimbusds:nimbus-jose-jwt` 10.11.1, Apache-2.0, 834 KB: library of the relay.
- `ktorio/ktor` 3.6.3, Apache-2.0: `RateLimiter` of `ktor-server-rate-limit` is public, with `tryConsume` (read).

### Authelia 4.39.28, real binary (run)

Setup: own configuration on localhost, a public client with the audiences of Grafana and the relay, explicit mode.

| Step                                                                     | Result                                                         |
| ------------------------------------------------------------------------ | -------------------------------------------------------------- |
| Authorize with both resources, exchange the code without `resource`      | `aud` has both, `typ` is `at+jwt`, RS256                       |
| Then refresh for the relay                                               | 200, `aud` is only the relay                                   |
| Then refresh for Grafana                                                 | **400 `invalid_target`**                                       |
| Other order: refresh for Grafana, relay, Grafana, relay, Grafana         | 200, 400, 200, 400, 200. The Grafana login survives            |
| Exchange the code with `resource` of Grafana, then refresh for the relay | 400. The code exchange narrows too                             |
| ID token mode: authorize and refresh only with the relay                 | Each time: access token for the relay, ID token for the client |
| Second authorization in the same browser, also with `prompt=none`        | The consent page again, because of `offline_access`            |
| `userinfo` with the relay token                                          | 200 with groups, name and `sub`                                |
| `jwks.json`                                                              | `Cache-Control: no-store`                                      |

The fourth row decides the order in section 4.2 of the draft. A refused refresh does not consume the refresh token.

### The library of Authelia (run, its own integration test harness, with the parameter `audience`)

- 0.3.2: refresh A, refresh B gives `invalid_target`. 0.4.8: five refreshes in alternation give 200.
- 0.3.2 with a patch of two lines gives 200 for all. The patch is in `SanitizeRestoreRefreshTokenOriginalRequester` and also
  restores the requested and granted audience and resource.
- Assumed: the patch can be applied to the vendored source in the nixpkgs build. No Authelia was built with it.

### Grafana 13.4.0, real binary (run)

`expect_claims.aud` had the Grafana URL and the client ID. Grafana accepted the ID token of Authelia (200, role from the
groups) and refused the relay token (401 `jwt.invalid`). This proves that a relay token is useless at Grafana.

### Other providers (read, not run)

| Provider            | Finding                                                                                                  | Login at the relay   |
| ------------------- | -------------------------------------------------------------------------------------------------------- | -------------------- |
| Keycloak 26.8.4     | Resource indicators are experimental, one resource per grant, a refresh needs the same one               | Relay token          |
| Authentik 2026.11.1 | The documentation says that RFC 8707 is not implemented. `aud` is the client ID                          | Relay token          |
| Zitadel 4.23.2      | The parameter always gives `invalid_target`. Audiences come from own scopes and stay for each refresh    | Relay token          |
| Kanidm 1.12.4       | `aud` is the client name. `resource` exists only in the token exchange, for the same client              | Relay token          |
| Dex 2.46.1          | No RFC 8707 found. Cross-client audiences with the scope `audience:server:client_id:`, not read in depth | Relay token          |
| Pocket ID 3.5.0     | RFC 8707 with one resource per grant. A change at the refresh was not checked                            | Assumed: relay token |

Token exchange (RFC 8693): Authelia has none. The others tie it to confidential clients or own rules. The app is a public
client, so it is not a way for all of them.

### Libraries for the JWT

| Candidate                  | Dependencies                                              | Result                                          |
| -------------------------- | --------------------------------------------------------- | ----------------------------------------------- |
| nimbus-jose-jwt 10.11.1    | None mandatory. Tink and BouncyCastle are optional (read) | Chosen. Key cache, rate limit, outage tolerance |
| ktor-server-auth-jwt 3.6.3 | java-jwt, jwks-rsa, Jackson, Guava (read)                 | Many more entries in `nix/relay-deps.json`      |
| jose4j 0.9.7               | slf4j-api                                                 | Fewer functions for the key cache               |
| jjwt                       | Own modules and a JSON library                            | Last release in August 2025                     |

Run with a real Authelia token and nimbus 10.11.1 on Java 17:

- Accepted: the relay token. Accepted 50 s after its end, refused 70 s after its end.
- Refused: ID token (`typ`), a token for Grafana, HS256 with the public key, `alg: none`.
- **Accepted: a token with two audiences.** The relay thus needs its own check for exactly one value.
- `RateLimitedJWKSetSource` permits two requests per interval (read). A custom `JWKSetSource` can use `HttpExchange`, which
  follows no redirect (read). `System.currentTimeMillis` is used for the cache, so tests need short times or a fake source.

### Migration (run, SQLite 3.55.0, WAL, `STRICT`)

A file with 100 devices of version 2 keeps each ID, endpoint and time, and `foreign_key_check` is empty. One `INSERT ... ON
CONFLICT` statement moves a device from `shared` to its user, refuses a device of another user and applies both limits. A
delete of a user from a second connection removes its devices for the first one. Script: `ru/mig.py`. Each connection
needs `PRAGMA foreign_keys = ON`, also the one of the command.

## B) Implementation with what exists

### Reused unchanged

`RelayHttp` rules (HTTPS, no redirect), `AuthenticatedHttp` refusal of the relay host, `SealedStorage`, `Secret`,
`SharedSecret`, `readSecretFile`, `HttpExchange`, `Outbox`, `RelayTasks`, `LabelMatcher` and its RE2/J evaluation,
`String.toLabelMatcher` for commands and the groups file, `PushRegistrar.sync` once a day, `PushRegistrar.leave`.

### Reused with a change

- `relay`: `Main.kt` (arguments), `RelaySettings`, `RelaySecrets` (shared token optional), `RelayCall.hasAccess` (gives a
  user), `RelayDatabase.MIGRATIONS` (third entry), `Device`, `DeviceStore`, `AlertFanOut`, `PushRoutes`, `HistoryRoute`,
  `OccurrenceStore.takeMatching` (scope), `RelayServer` (status, metadata).
- `core:auth`: `PendingLogin.addressAt` (a parameter two times, which the map `parameters` cannot hold), `BrowserLogin`,
  `OidcServer.refresh` (`resource`), `OidcTokens`, `SessionCredentials` (same mutex), `RelayConnection`, `StoredRelay`.
- `core:notify`: `ProfileNotifications`, `DeviceRegistry`, `PushRegistrar`. `core:alerts`: `AlertScope`.
- `data:relay`, `feature:settings` (`relay/`), `feature:notifications`, `core:ui` (matcher editor of `feature:silences`).
- `nix/relay-module.nix`, `nix/relay-test.nix`, `nix/relay-deps.json` by `scripts/update-relay-lock.sh`.

### New

- `relay`: `RelayUser`, `UserStore`, `ProviderLogin`, `ProviderKeys`, `GroupRules`, `UserCommand`, `UserLimits`.
- `core:auth`: `RelayMetadata`, `ProviderRelayToken`. `core:notify`: `DeviceRegistration`. `core:health`: `RelayAccount`.

Spec 4.3: no new module and no new graph line. `core:health` and `core:notify` already depend on `core:alerts` (read), so
`RelayAccount` and `DeviceRegistration` can use `AlertScope` and `LabelMatcher`.

### Work packages

1. **Scope and wire types** (`core:alerts`, `core:notify`, `testing:fakes`). First, all others need it.
2. **Users in the relay** (`relay`: migration, stores, relay tokens, commands, limits). After 1.
3. **Filter in the relay** (`AlertFanOut`, `OccurrenceStore`, `HistoryRoute`, `PushRoutes`). After 2, same files.
4. **OIDC in the relay** (`ProviderLogin`, `ProviderKeys`, settings, lock). After 2, parallel to 3.
5. **Two resources in the login** (`core:auth`). Parallel to 2, 3 and 4, with `SimulatedStack`.
6. **App** (`data:relay`, `feature:settings`, `feature:notifications`, `core:ui`). After 1 and 5.
7. **Stack and virtual machine** (`nix/`, `dev/stack/`, `scripts/`, `testing/stack`). The patch and the clients can start at
   once. The tests need 2 to 5.
8. **Documentation** (`docs/`). Last, with screenshots.

### Test stack

- `dev/stack/authelia.yml`: the relay URL in the audiences of `dragoneye`, a client `dragoneye-id`.
- `dev/stack/grafana.ini`: `dragoneye-id` as a second audience. The test that Grafana refuses the ID token of the client
  `dragoneye` stays valid, because its audience is another client ID.
- `scripts/stack-relay.sh`: `auth.<domain>` in the hosts file. It has only `ntfy.<domain>` now (read).
- `scripts/stack-setup.sh`: the groups file and the OIDC variables.
- `nix/stack.nix`: Authelia with the patch.
- `nix/relay-test.nix`: `services.authelia` of nixpkgs, which exists (read). A Python script with only the standard library
  can do the login with the consent page (run, `ru/run/t.py`).

## C) Risks and what cannot be proven here

- The release date of the Authelia correction is unknown. Until then, a user of the default mode needs a relay token.
- The patched Authelia is not built. If the patch does not apply, the stack can prove only the ID token mode.
- Keycloak, Authentik, Zitadel, Kanidm, Dex and Pocket ID are not in the stack. Their rows are read, not run.
- FCM needs a device and an own Firebase project. The stack proves the filter and the removal with UnifiedPush at ntfy.
- The filter is not an access control for alerts. A user with Grafana access to Alertmanager sees all of them there.
- A user whom the provider removes can get push messages for up to 7 days. The relay has no signal from the provider.
- A second resource at the authorization can break the login at a provider that refuses it. The app repeats the login
  without the relay, and the user sees the browser two times. Section 4.1 of the draft limits this to relays with OIDC.
- The memory limit of the relay (`-Xmx128m`) with the new library is not measured.
