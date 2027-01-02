---
title: Development environment and test stack
---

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
kotlin-language-server, jscpd and Node.js. It sets `JAVA_HOME`, `ANDROID_HOME` and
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

A push is refused if the name of the branch does not start with a type such as
`feat/`, `fix/` or `docs/`, followed by a short description in lower case. If a
branch has another name, rename it with `git branch -m feat/chart-zoom` and push
again. The job `Flake check` checks the name of a pull request as well.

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

To check the formatting, the file sizes, duplicated code, secrets, the Renovate
configuration and the GitHub workflows, to test the scripts in `scripts/`, to check
the images of this documentation and to build it, and to test the relay as a service, run:

```sh
nix flake check
```

Nix only sees files that git knows. If a check cannot find a new file, add the
file with `git add` first.

On Linux, the check `relay` builds the [relay package](#relay-package) and starts it in
a virtual machine, and the check `relay-image` does the same with the [relay image](#relay-image). Without KVM, QEMU emulates the processor, and the check `relay` takes about
10 minutes.

Apart from the relay package, `nix flake check` does not run Gradle. The
[pipeline](#pipeline) runs both.

The tests of the scripts are in `scripts/tests/`. To run one of them alone, run for
example `scripts/tests/run.sh release.test.sh` in the development shell.

## Gradle

Run `gradle` in the development shell. There is no Gradle wrapper, because a
wrapper downloads its own Gradle instead of the one that Nix provides.

To run the tests and all checks of the Kotlin code, run:

```sh
gradle check
```

| Check               | Fails if                                                                                                                                                         |
| ------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| Kotlin compiler     | There is a warning.                                                                                                                                              |
| detekt              | detekt, compose-rules or a rule of the `lint-rules` module has a finding.                                                                                        |
| ktlint              | A file is not formatted. `nix fmt` formats it.                                                                                                                   |
| Android Lint        | There is a warning.                                                                                                                                              |
| Unit tests          | A test fails, or a screen looks different from its reference image.                                                                                              |
| Architecture tests  | A module uses a module or library that it must not use, a test or a screenshot is missing, or a file that is ported from Grafana or uPlot is not in `NOTICE.md`. |
| Kover               | The tests of a module cover less than 70 % of its lines.                                                                                                         |
| Dependency analysis | A dependency is unused, or it is used but not declared.                                                                                                          |

The first run downloads the dependencies from Google and Maven Central. Maven
Central limits the downloads from one address and then answers as if the file did
not exist. If Gradle reports `Could not find` for a library that exists, wait and
run the command again.

To build the debug APKs of both flavors, run:

```sh
gradle :app:assembleFullDebug :app:assembleFossDebug
```

The APKs are in `app/build/outputs/apk/full/debug/` and
`app/build/outputs/apk/foss/debug/`. The flavor `foss` has the application ID
`org.dr460nf1r3.dragoneye.foss`, so both can be installed on one phone.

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
cd docs/src/content/docs
mkdir -p images/alerts
ln -s ../../../../../../feature/alerts/src/test/screenshots/List_brand_dark.png images/alerts/list.png
```

Then add it to the page with an alt text and the path `images/alerts/list.png`. If
the image is wide, end the name of the link with `-wide.png`, otherwise it is shown
with the width of a phone. If you rename or delete a reference image, the check of
the documentation names the page with the broken link. To run only this check, use
`scripts/check-docs-images.sh`.

The images show the dark theme with the DragonEye colours. The test of such an image needs
the annotation `@DocumentationImage` and qualifiers for the night:

```kotlin
@Test
@DocumentationImage
@Config(qualifiers = PHONE_DARK)
fun offline() = screen("List_offline", OFFLINE)
```

All other images have the colours of the wallpaper. If a page links an image that is light or
has other colours, an architecture test fails and names the image.

The preview of a page on GitHub may not show the images, because they are symbolic
links. See [Documentation](#documentation) for a preview that has them.

### Texts

English is in the folder `values` of each module and German in `values-de`. Change both
in the same commit, otherwise `gradle :architecture-tests:test` fails. Do not add the
other languages, because they come from [Weblate](translation.md).

If you remove a text, remove it from all folders `values-*`. Do the same with the
translations of a text that gets other placeholders. The test names each of them.

Put a new text into `src/main/res/values/strings.xml` or into a file `strings_<part>.xml`
next to it, because Weblate does not find another file. If a text needs an explanation,
write a comment above it, which the translators see. A text that must not be translated
needs `translatable="false"`.

To offer a new language in the app, add it to `localeFilters` in
`build-logic/src/main/kotlin/dragoneye.application.base.gradle.kts` and to `LanguagesTest`.
A language with a region has the form `pt-rBR`. Look at the screens with the longest texts
in this language, also on the watch, and add it to the page
[Appearance and language](appearance.md#language).

### Documentation

This documentation is a [Starlight](https://starlight.astro.build/) project in `docs/`.
The pages are Markdown files in `docs/src/content/docs/`. To see them while you edit,
run:

```sh
cd docs
npm ci
npm run dev
```

The command prints the address of the preview. The preview has no search, because only
the build makes the index of the search.

A page starts with its title in the front matter, so it has no heading of the first
level. Add a new page to `docs/sidebar.mjs`, or the check of the documentation fails.
To link another page, use the name of its file, for example `alerts.md` or
`profiles.md#app-lock`.

The preview does not check the links. To check them, run `npm run build`, which fails
if a link has a wrong page or a wrong heading. `nix build .#checks.x86_64-linux.docs`
does the same and also checks the images.

### Release builds

To build the release APKs of both flavors and of the watch app, and the archive of the relay, run:

```sh
gradle :app:assembleFullRelease :app:assembleFossRelease :wear:app:assembleRelease :relay:distTar
```

R8 removes unused code and resources from these APKs. They are not signed, so
Android does not install them. `scripts/sign-release.sh` signs them in the pipeline,
and there is no signing configuration in Gradle.

The APKs contain the baseline profiles of the libraries, for example of Compose, and the
[profile of the app](#baseline-profile).

A second build of the same commit gives the same files, byte for byte, if it uses the
same development shell. To check this, commit your changes, build the files with the
command above and run `scripts/check-reproducible.sh`. It builds them again from a clone
in another directory and prints the checksums that differ. An APK contains the hash of its commit. In a git worktree the
Gradle plugin does not find the commit, so an APK from there differs in this file.

### Baseline profile

A baseline profile lists the code that Android compiles before the first start of the
app. The module `testing:baselineprofile` records it on a device, from the start to the
first dashboard. Record it again after a large change of the start or of the dashboard
screen, because the build ignores the lines for code that does not exist anymore.

Start the [emulator](#emulator) in another terminal, or connect one device that permits
`adb root`, and run:

```sh
with-stack scripts/baseline-profile.sh
```

The script installs the CA of the test stack on the device and writes the profile to
`app/src/main/generated/baselineProfiles/`. Commit this directory. The architecture tests
fail if the profile is missing.

The recording uses a build without R8, because R8 gives short names such as `Lb45;` to the
classes and these names change with each build. If the profile has such names, the
architecture tests refuse it.

`ScriptedSetupTest` finds the elements of the steps until the login on the real screens, so
a changed screen fails there and not first in the recording. The recording sets the
language of the app, and not of the device, to English.

### Relay package

`nix build .#relay` builds the relay with its own Java runtime. Nix has no network
during the build, so `nix/relay-deps.json` has the address and the checksum of each file
that Gradle needs. After an update of a library of the relay or of a Gradle plugin, the
build fails with `Could not resolve`. Write the file again in the development shell:

```sh
scripts/update-relay-lock.sh
```

The script downloads all files again, because it starts Gradle with an empty cache. If
Maven Central refuses the downloads, wait and repeat the command.

The job `Relay cache` uploads this package to the [binary cache](relay.md#nixos) after each release. It needs an
API key of the Gradient server with write access to the cache. Save the key as the secret `GRADIENT_TOKEN` in a
GitHub environment with the name `relay-cache`, and permit only version tags for this environment. Without
the key, only the job `Relay cache` fails, and the release is complete. Save the key and start the job again.

### Relay image

`nix build .#relay-image` makes the [container image](relay.md#container) of the relay for the processor of
your machine. To load it into Docker, run:

```sh
docker load --input result
```

`nix build .#relay-image-index` makes the images for amd64 and arm64 in one directory, which is what a
release publishes. The image does not contain the whole packages of Nix, because the package of Java
alone has more than 500 MiB. `nix/relay-image.nix` copies only the libraries that Java opens, and `jlink` makes
a Java runtime with only the modules in the list `modules`. If a library of the relay needs another
module, the relay fails with `NoClassDefFoundError`. Add the module to the list.

On Linux, the flake check `relay-image` starts the image in a virtual machine with the files and the
commands of the user documentation. It also fails if the image has more than 50 MB. The check does not run the
image for the other processor. The flake check `relay-image-index` only builds the images for both.

A new package in the registry of GitHub is private. After the first release with the image, set its visibility to public in the
settings of the package, or nobody else can download it.

### Dependency updates

All versions of the libraries and Gradle plugins are in
`gradle/libs.versions.toml`. Renovate reads this file and `renovate.json`, and
proposes the updates. It merges an update without a review only if all checks of the
pipeline are green. An update that needs a new `nix/relay-deps.json` fails the job
`Flake check` until you add the file to its branch. Breaking updates and a new `flake.lock` always need a review.

### Version

The version is the `versionName` line in `app/build.gradle.kts`. The `versionCode`
is calculated from it: major × 10000 + minor × 100 + patch. The minor and patch
numbers must be below 100, otherwise the build fails.

## Pipeline

The workflow `.github/workflows/ci.yml` runs all checks on GitHub Actions. All tools
come from the flake, as on a development machine. Most jobs use the shell
`nix develop .#ci`, which is the development shell without the emulator, its system
image and the git hooks.

### Downloads of Gradle

Maven Central answers the address ranges of the GitHub runners with status 429. The action `gradle-cache` thus
copies an init script to the runner, which replaces `repo.maven.apache.org` with the mirror of Maven Central that
Google hosts. The repositories of the project do not change. On a cloud machine with the same error, copy
`.github/actions/gradle-cache/maven-central-mirror.init.gradle.kts` to `~/.gradle/init.d/`.

### Jobs

| Job               | Content                                                                                                             | Runs for   |
| ----------------- | ------------------------------------------------------------------------------------------------------------------- | ---------- |
| `Flake check`     | `nix flake check`                                                                                                   | branches   |
| `Release tag`     | The tag, the fingerprint of the signing key and the environment `release`                                           | tags       |
| `Gradle check`    | `gradle check` and the coverage report                                                                              | branches   |
| `Test stack`      | `nix run .#stack-test` and `gradle stackTest`                                                                       | branches   |
| `Release build`   | The release APKs of both flavors and of the watch app, without a signature, and the relay, built twice and compared | everything |
| `End to end`      | `scripts/e2e.sh` with these APKs on the emulator                                                                    | branches   |
| `Pipeline result` | Fails if a job before it failed, was cancelled or was skipped by mistake                                            | everything |
| `Sign`            | Signed APKs, the F-Droid repository and checksums, after an approval                                                | tags       |
| `Release`         | The attestation and the GitHub release with the files of `Sign`                                                     | tags       |
| `Relay image`     | The container image of the relay in the registry of GitHub, and its attestation                                     | tags       |
| `Relay cache`     | The Nix package of the relay in the binary cache                                                                    | tags       |
| `Website`         | The documentation and the F-Droid repository of the release on GitHub Pages                                         | tags       |

`Flake check` runs first, and a job does not start if a job that it needs has
failed. A tag must be on `main`, whose own run has the tests, so the run of a tag
only builds, signs and publishes. `Pipeline result` is the only check that a branch rule of GitHub needs. The
names must not change without a reason, because a branch rule finds a check by its
name. `nix flake check` compares the table with the workflow.

The summary of the run shows the line coverage of each module and the change since
the last run on `main`. The full report of Kover is the artifact `coverage`. The
artifact `r8-mappings` translates a stack trace of the release APKs. GitHub deletes
both after 90 days by default.

### Triggers

The workflow starts for each pull request, for each push to `main` and for each version tag. It can also be
[started manually](#manual-start). `.github/enable-triggers.patch` has these triggers, and a check compares
the workflow with it. To go back to a manual start only, reverse the patch and commit the change:

```sh
git apply --reverse .github/enable-triggers.patch
git commit -am "ci: start the pipeline only manually"
```

Do not delete the patch. `nix flake check` tests that the workflow has
either the manual trigger or exactly the triggers of the patch. If you change the
first lines of `ci.yml` and the patch does not fit any more, the check fails.

Then add a branch rule for `main` that requires the check `Pipeline result`.

### Manual start

A pull request runs all jobs except `Release tag` and the jobs that follow `Pipeline result`. To run the pipeline for a
branch that has no pull request, push the branch and start the workflow for it:

```bash
gh workflow run ci.yml --ref <branch>
```

You can also open _Actions_ on GitHub, select the workflow _Pipeline_, click _Run workflow_ and choose the branch.

A manual start on a branch runs the same jobs as a pull request. If `End to end` fails or
is skipped, `Pipeline result` fails as well. A later push to the branch does not stop the run, but a second manual
start on the same branch waits until the first one has ended. A manual start on a version tag runs the
release too, which waits for its approval.

### End-to-end test

The job `End to end` signs the APKs with a key that it creates for the run, starts
the emulator and installs the CA of the test stack as a user certificate. For each
flavor it creates a profile, signs in to Grafana with the user `local`, starts the
app again and opens the dashboard _Node overview_. It then runs a query, acknowledges
the alert `AlwaysFiring` and undoes this, creates a silence and allows the notifications.
At the end it turns on the airplane mode and checks that the app shows the last alerts.
It does not test a push message. To run it on a Linux machine with
KVM, make a [release build](#release-builds) and run:

```sh
with-stack scripts/e2e.sh . e2e-evidence
```

Both flavors are installed at the same time.

The script finds the elements of the onboarding, the profile form and the login by their
test tags, which are in `SetupTags.kt`. If you rename a tag or change the order of the
pages, `ScriptedSetupTest` fails until `sign_in` in `scripts/e2e.sh` and
`BaselineProfileGenerator.kt` have the same change. All other steps find English texts,
so the script sets the language of the emulator to `en-US`.

The script fails if `/dev/kvm` is missing. If the app crashes, the script stops at once and prints
the exception and its causes. If a step fails, the script also prints what the screen has at
this moment. Each tap must change something on the screen, or the script repeats it and then fails with
`the tap on ... had no effect`. After a failure, the directory
`e2e-evidence` has a screenshot, the videos, the output of logcat and the log of
each process of the test stack without its tokens. The pipeline uploads it as an artifact.

## Emulator

To start an Android emulator, run:

```sh
nix run .#emulator
```

The first start creates the device in `.dev/avd`. To delete the device, delete this
directory. Options after `--` go to the emulator, for example
`nix run .#emulator -- -no-window`. If the first one is `wear`, the command starts a watch
with Wear OS instead of a phone. The first start of the command downloads the system images of both.

On Linux the emulator needs KVM. If the command prints `the emulator needs KVM`, turn on
the virtualization in the firmware and add your user to the group `kvm`. A virtual
machine or a container often has no KVM. The command exists on x86_64 Linux and on
Macs with an Apple processor.

To use the app with the [test stack](#test-stack), start the stack and forward its port.
Then install the app:

```sh
adb reverse tcp:8443 tcp:8443
adb install app/build/outputs/apk/full/debug/app-full-debug.apk
```

The host names of the stack are `127.0.0.1`, which is the device itself without
`adb reverse`. Copy the [CA file](#certificate) to the device with
`adb push <file> /sdcard/Download/`, install it in the security settings of Android as a
CA certificate, and enable _Trust user certificates_ in the profile of the app.

## Test stack

The test stack runs on Linux only, because nixpkgs marks a part of Authelia as
broken on macOS.

To start the test stack, run:

```sh
nix run .#stack
```

This starts Authelia, Caddy, Grafana, Prometheus, Alertmanager, Loki,
node_exporter, ntfy and the relay. In the development shell, the same command is available as `stack`. The
command first builds the relay from the repository with Gradle. If this build fails,
the stack does not start. To start another relay, for example the
[package](#relay-package), set `DRAGONEYE_RELAY` to its directory, which has the start
script in `bin/`:

```sh
DRAGONEYE_RELAY=$(nix build --no-link --print-out-paths .#relay)/share/dragoneye-relay stack
```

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
| `StackStream`     | Opens WebSockets through Grafana with the login of the app and the token of a Viewer.                                                                                            |
| `ScriptedBrowser` | Does the browser part of a login and gives the redirect URI that the app receives.                                                                                               |

### Service URLs

| Service      | URL                                            |
| ------------ | ---------------------------------------------- |
| Authelia     | `https://auth.127.0.0.1.sslip.io:8443`         |
| Grafana      | `https://grafana.127.0.0.1.sslip.io:8443`      |
| Prometheus   | `https://prometheus.127.0.0.1.sslip.io:8443`   |
| Alertmanager | `https://alertmanager.127.0.0.1.sslip.io:8443` |
| Relay        | `https://relay.127.0.0.1.sslip.io:8443`        |
| ntfy         | `https://ntfy.127.0.0.1.sslip.io:8443`         |

To use a domain other than `127.0.0.1.sslip.io`, set the `DRAGONEYE_DOMAIN`
environment variable before you start the stack.

The services listen on `127.0.0.1`. If another program uses one of the following
ports, the stack does not start completely:

| Service       | Port |
| ------------- | ---- |
| ntfy          | 2586 |
| Grafana       | 3000 |
| Loki          | 3100 |
| Caddy         | 8443 |
| Prometheus    | 9090 |
| Authelia      | 9091 |
| Alertmanager  | 9093 |
| Relay         | 9095 |
| Loki (gRPC)   | 9096 |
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
`.dev/stack/relay/history.db`. The relay has a shared token in
`.dev/stack/relay/access-token`, the group `db` for the alerts with `team="db"`, and does not accept a login of Grafana. The relay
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

### Logs

Loki has no login and no host name at Caddy. You can read it through the data source
`loki` of Grafana, with any user of the stack. For example, to read the lines of the
target that is down, run:

```sh
curl --cacert .dev/stack/caddy/pki/authorities/local/root.crt \
  --header @<(printf 'Authorization: Bearer %s' "$(<.dev/stack/grafana-viewer-token)") \
  --get --data-urlencode 'query={job="missing"}' \
  https://grafana.127.0.0.1.sslip.io:8443/api/datasources/proxy/uid/loki/loki/api/v1/query_range
```

Grafana refuses a POST request to this data source with status 403, so a query must be
a GET request.

When the stack starts, `scripts/stack-logs.sh` sends the lines of
`dev/stack/loki-lines.json` to Loki. No other process writes logs. The `age` of a line
is its time in seconds before the start, so the newest line is two minutes old when the
stack is ready.

| `job`     | `instance`       | `level`                 | Lines   | Format |
| --------- | ---------------- | ----------------------- | ------- | ------ |
| `node`    | `127.0.0.1:9100` | `info`, `warn`, `error` | 3, 1, 1 | JSON   |
| `missing` | `127.0.0.1:9199` | no label                | 4       | logfmt |

The labels `job` and `instance` are the ones of the targets in Prometheus. The alert
`TargetDown` has them as well, and it fires for the job `missing`. Two lines of this job
have the same time. Three lines have a `request_id` as structured metadata, and the ID
`req-0002` is in both jobs. Loki itself adds the label `service_name` and the structured
metadata `detected_level` to each line.

Each start deletes `.dev/stack/loki`, because Loki would otherwise also have the lines of
the earlier starts. Lines that you send to Loki yourself are lost too. A query without
`start` only reads the last hour, so it does not find the known lines if the stack runs
for longer than that.

The Loki of the stack permits two live tails at the same time, so that a test can reach the
limit. A live tail in the app and one in Grafana are enough to get _Too many live tails_.

If you change a line, also change the checks in `scripts/stack-test-logs.sh` and in
`LogsPanelStackTest`.

### Push

ntfy is the push server for UnifiedPush. The relay sends its messages to the address
of ntfy at Caddy, as it does to a push server on the internet. `scripts/stack-relay.sh`
gives the relay a trust store with the CA of the stack and a file with the host name of
ntfy. Everybody on the machine can read the messages, because the ntfy of the stack has
no login, but only the test that registered the device can decrypt them.

To see the messages that a topic got, run:

```sh
curl --cacert .dev/stack/caddy/pki/authorities/local/root.crt \
  'https://ntfy.127.0.0.1.sslip.io:8443/<topic>/json?poll=1'
```

FCM is not a part of the stack, because it needs a project at Google.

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
