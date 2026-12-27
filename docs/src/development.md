# Development environment and test stack

You need [Nix](https://nixos.org/download/) with the `nix-command` and `flakes`
features enabled. Run all commands on this page in the repository.

## Development shell

To enter the development shell, run:

```sh
nix develop
```

If you use direnv, run `direnv allow` once. The shell is then loaded whenever you
enter the directory.

The shell provides JDK 21, Gradle 9, the Android SDK, ktlint,
kotlin-language-server, jscpd and mdBook. It sets `JAVA_HOME`, `ANDROID_HOME` and
`ANDROID_SDK_ROOT`. On x86_64 Linux the Android SDK needs about 11 GiB of disk
space, because it includes the emulator and a system image. The emulator is not
available on aarch64 Linux.

`flake.nix` adds the binary cache of
[Chaotic-Nyx](https://github.com/chaotic-cx/nyx), which provides jscpd. Nix only
uses it if you are a trusted user and accept the configuration of the flake, for
example with `--accept-flake-config`. Otherwise jscpd is built locally.

The shell also installs the git hooks. A commit is refused if its message is not
a [conventional commit](https://www.conventionalcommits.org), if a file is not
formatted, if a source file has more than 400 lines, if jscpd finds duplicated
code or if trufflehog finds a secret. When the formatting hook refuses a
commit, it has already formatted the files. Add them again with `git add` and
repeat the commit.

trufflehog searches the staged changes for text that looks like a credential, for
example a private key or a URL with a password. It does not test whether the
credential works and does not need a network, so it also refuses fake
credentials. If a line contains a fake one on purpose, add `trufflehog:ignore` in
a comment on the same line. A comment on the line above has no effect.

## Formatting and checks

To format all files, run:

```sh
nix fmt
```

To check the formatting, the file sizes, duplicated code, secrets and the Renovate
configuration, to check the images of this documentation and to build it, run:

```sh
nix flake check
```

Nix only sees files that git knows. If a check cannot find a new file, add the
file with `git add` first.

`nix flake check` does not run Gradle. The GitHub workflows run both, but they
start only manually until the repository is public.

## Gradle

Run `gradle` in the development shell. There is no Gradle wrapper, because a
wrapper downloads its own Gradle instead of the one that Nix provides.

To run the tests and all checks of the Kotlin code, run:

```sh
gradle check
```

| Check               | Fails if                                                                                                                                         |
| ------------------- | ------------------------------------------------------------------------------------------------------------------------------------------------ |
| Kotlin compiler     | There is a warning.                                                                                                                              |
| detekt              | detekt, compose-rules or a rule of the `lint-rules` module has a finding.                                                                        |
| ktlint              | A file is not formatted. `nix fmt` formats it.                                                                                                   |
| Android Lint        | There is a warning.                                                                                                                              |
| Unit tests          | A test fails, or a screen looks different from its reference image.                                                                              |
| Architecture tests  | A module uses a module or library that it must not use, a test is missing, or a file that is ported from Grafana or uPlot is not in `NOTICE.md`. |
| Kover               | The tests of a module cover less than 70 % of its lines.                                                                                         |
| Dependency analysis | A dependency is unused, or it is used but not declared.                                                                                          |

The first run downloads the dependencies from Google and Maven Central. Maven
Central limits the downloads from one address and then answers as if the file did
not exist. If Gradle reports `Could not find` for a library that exists, wait and
run the command again.

To build the debug APKs of both flavors, run:

```sh
gradle :app:assembleFullDebug :app:assembleFossDebug
```

The APKs are in `app/build/outputs/apk/full/debug/` and
`app/build/outputs/apk/foss/debug/`.

Gradle does not download Android SDK packages. If the build needs a package that
is not in `nix/android-sdk.nix`, it fails.

### Screenshots

The reference images are in `src/test/screenshots/` of each module with a user
interface. If a screen looks different from its image, the test fails and writes a
comparison image to `build/outputs/roborazzi/` of the module. If the change is
correct, record the images again and commit them. The libraries have no flavors, so
the task has another name there:

```sh
gradle :feature:dashboards:recordRoborazziDebug
gradle :app:recordRoborazziFullDebug
```

Look at each changed image before you commit it, because the command also records
a defect.

The images of this documentation are symbolic links to reference images, so they
change with them. To add an image to a page, link it in the directory of the page:

```sh
mkdir -p docs/src/images/alerts
ln -s ../../../../feature/alerts/src/test/screenshots/List_phone.png docs/src/images/alerts/list.png
```

Then add it to the page with an alt text and the path `images/alerts/list.png`. If
the image is wide, end the name of the link with `-wide.png`, otherwise it is shown
with the width of a phone. If you rename or delete a reference image, the check of
the documentation names the page with the broken link. To run only this check, use
`scripts/check-docs-images.sh`.

The preview of a page on GitHub may not show the images, because they are symbolic
links. To see the page with its images, run `mdbook serve docs`.

### Dependency updates

All versions of the libraries and Gradle plugins are in
`gradle/libs.versions.toml`. Renovate reads this file and `renovate.json`, and
proposes the updates.

### Version

The version is the `versionName` line in `app/build.gradle.kts`. The `versionCode`
is calculated from it: major × 10000 + minor × 100 + patch. The minor and patch
numbers must be below 100, otherwise the build fails.

## Test stack

The test stack runs on Linux only, because nixpkgs marks a part of Authelia as
broken on macOS.

To start the test stack, run:

```sh
nix run .#stack
```

This starts Authelia, Caddy, Grafana, Prometheus, Alertmanager, node_exporter and
the relay. In the development shell, the same command is available as `stack`. The
command first builds the relay from the repository with Gradle. If this build fails,
the stack does not start.

| Command                   | Purpose                                                 |
| ------------------------- | ------------------------------------------------------- |
| `nix run .#stack`         | Start the test stack.                                   |
| `nix run .#stack -- info` | Print the service URLs, the users and the CA file.      |
| `nix run .#stack -- down` | Stop a test stack that runs in another terminal.        |
| `nix run .#stack-test`    | Start the stack, run the smoke test and stop the stack. |

### Integration tests

The tests in `src/stackTest/` of a module run against the test stack, with real
logins. The suite of `core:dashboard` wires the real login, data sources and
dashboard engine, and goes the way of a user from each login method to the saved
data without a connection. `gradle check` compiles them and runs detekt on them, but
does not run them. To start the stack, run all of these tests and stop the stack,
run the following command in the development shell:

```sh
with-stack gradle stackTest
```

`with-stack` also stops the stack if a test fails. If the stack is running before,
`with-stack` uses it and does not stop it. In that case you can also run
`gradle stackTest` alone, or the tests of one module, for example with
`gradle :testing:stack:stackTest`.

If the stack does not run, the tests fail with `The test stack does not answer`.
They are never skipped. The host names need no DNS, because the tests connect each
host to `127.0.0.1`. The tests only trust the CA of the stack.

To add the suite to a JVM module, apply the plugin `dragoneye.stack.test` in its
`build.gradle.kts`. The suite can use the `internal` declarations of its module.

If the stack is not running, `with-stack` starts it and waits until Prometheus has
enough metrics for a chart. With an empty state directory this takes about 30
seconds. The module `testing:stack` has the parts that these tests need:

| Class             | Purpose                                                                                                                                                                          |
| ----------------- | -------------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| `TestStack`       | The URLs, the profile, the CA and an HTTP client for the stack. `TestStack.LOCAL_USER`, `TestStack.LOCAL_PASSWORD` and `TestStack.serviceToken` are the login data without OIDC. |
| `StackAlert`      | An alert with a unique name that a test fires and resolves.                                                                                                                      |
| `eventually`      | Repeats a read until the answer has the expected state.                                                                                                                          |
| `StackHttp`       | Calls Grafana with the token of a test user.                                                                                                                                     |
| `ScriptedBrowser` | Does the browser part of a login and gives the redirect URI that the app receives.                                                                                               |

### Service URLs

| Service      | URL                                            |
| ------------ | ---------------------------------------------- |
| Authelia     | `https://auth.127.0.0.1.sslip.io:8443`         |
| Grafana      | `https://grafana.127.0.0.1.sslip.io:8443`      |
| Prometheus   | `https://prometheus.127.0.0.1.sslip.io:8443`   |
| Alertmanager | `https://alertmanager.127.0.0.1.sslip.io:8443` |
| Relay        | `https://relay.127.0.0.1.sslip.io:8443`        |

To use a domain other than `127.0.0.1.sslip.io`, set the `DRAGONEYE_DOMAIN`
environment variable before you start the stack.

The services listen on `127.0.0.1`. If another program uses one of the following
ports, the stack does not start completely:

| Service       | Port |
| ------------- | ---- |
| Grafana       | 3000 |
| Caddy         | 8443 |
| Prometheus    | 9090 |
| Authelia      | 9091 |
| Alertmanager  | 9093 |
| Relay         | 9095 |
| node_exporter | 9100 |

### Users

| User     | Group     | Password    |
| -------- | --------- | ----------- |
| `dragon` | `admins`  | `dragoneye` |
| `editor` | `editors` | `dragoneye` |
| `viewer` | `viewers` | `dragoneye` |

These users belong to Authelia. When the stack starts, it also creates two accounts
in Grafana, for the login methods without OIDC:

- The user `local` with the password `dragon:eye` and the role Editor. Authelia
  does not know this user. The colon in the password is there on purpose, because
  the basic login separates the user and the password with a colon.
- The service account `dragoneye-viewer` with the role Viewer. Its token is in the
  file `.dev/stack/grafana-viewer-token`, and `TestStack.serviceToken` reads it from
  there. If the file is missing, start the stack once.

### Alert history

Alertmanager sends each alert to the relay, which keeps it in
`.dev/stack/relay/history.db`. The relay has its own access token in
`.dev/stack/relay/access-token` and does not accept a login of Grafana. The relay
also compares its history with Alertmanager every 15 seconds, so it has the alerts
that a silence hides. To read the alerts of the last hour, run:

```sh
curl --cacert .dev/stack/caddy/pki/authorities/local/root.crt \
  --header @<(printf 'Authorization: Bearer %s' "$(<.dev/stack/relay/access-token)") \
  --json "$(jq -n '{range: {start: (now - 3600 | todate), end: (now | todate)}}')" \
  https://relay.127.0.0.1.sslip.io:8443/api/v1/history/query
```

The secret of the webhook is in `.dev/stack/alertmanager/webhook-secret`. If you
delete one of these two files, the stack creates a new one at the next start.

### Certificate

Caddy signs the certificates with its own CA, which your browser does not trust.
The CA file is created at the first start:

```
.dev/stack/caddy/pki/authorities/local/root.crt
```

To check a service with curl, pass the CA file with `--cacert`:

```sh
curl --cacert .dev/stack/caddy/pki/authorities/local/root.crt https://auth.127.0.0.1.sslip.io:8443/api/health
```

### State

The stack keeps its keys, users and databases in `.dev/stack` in the repository,
which git ignores. To use another directory, set the `DRAGONEYE_STATE`
environment variable. To start with an empty state, stop the stack and delete
the directory. This also creates a new CA, so a device that trusts the old CA
file needs the new one.
