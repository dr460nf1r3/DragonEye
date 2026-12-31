# DragonEye: notes for agents

DragonEye is an Android app (Kotlin, Jetpack Compose) that shows and operates a
self-hosted Prometheus, Grafana and Alertmanager stack.
[docs/spec.md](docs/spec.md) is the specification. Read the sections that cover
your task before you start.

[docs/specs/](docs/specs/README.md) has one more specification for each larger feature, and
[docs/specs/open-issues.md](docs/specs/open-issues.md) has the known issues and what is not verified.

## Layout

- `app/`: navigation, Hilt wiring, app lock, the flavors `full` and `foss`. Its package `push`
  connects the push with the login, and `link` opens what a notification or a surface links to.
- `core/`, `data/`, `feature/`: the libraries. A contract is in a JVM module, and its implementation can be
  in another one. Section 4.3 of the specification has the module graph. Only `push:fcm`, `wear:phone` and
  `wear:watch` can use a Google library.
- `push/`: the push services and notifications. `wear/`: the watch app and its link to the phone app. `offline/`: the
  refresh in the background. `surface/`: widgets, tile, shortcuts. `update/`: the daily check for a new version.
- `relay/`: the relay service of section 4.6. It shares `core:alerts` and `core:notify`.
- `testing/`: only for tests. `fakes/`: a fake for each contract of a JVM module. `stack/`: login
  and HTTP client for the `stackTest` suites. `screens/`: the reference images, for the docs with `@DocumentationImage`.
  `baselineprofile/`: records the baseline profile of the app on a device.
- `lint-rules/`: the custom detekt rules of section 8.3. A gap is a role of `MaterialTheme.spacing` (section 5.2).
- `architecture-tests/`: the Konsist tests of section 8.4. They read the source of all modules and `NOTICE.md`.
- `NOTICE.md`: the files that are ported from Grafana and uPlot, and each drawable (section 9.5). A ported
  declaration needs an origin line in its KDoc. An icon of two modules is in `core:ui`, or in `core:look` for the watch.
- `build-logic/`: the convention plugins `dragoneye.*`. All shared build configuration is here, and a module only has its
  dependencies and namespace. `dragoneye.hilt.jvm` is Hilt for a JVM module, and `dragoneye.stack.test` adds the suite
  `stackTest`.
- `gradle/libs.versions.toml`: all dependency versions. Do not write a version in
  a build script, because Renovate only updates the catalog.
- `config/detekt/`, `.editorconfig`, `renovate.json`: the limits and the exceptions of
  detekt and ktlint, and the updates of Renovate. `lint.xml` and `wear/phone/lint.xml` have the ones of Android Lint.
- `flake.nix`: inputs, development shell, packages, apps and checks. The parts
  are in `nix/`. The `chaotic` input provides jscpd and does not follow our
  nixpkgs, because its binary cache only has builds with its own nixpkgs.
  - `android-sdk.nix`: platform, build tools, emulator and system image.
  - `devshell.nix`: the tools and environment variables of `nix develop`.
  - `formatter.nix`: treefmt. An exclude needs a comment with its reason.
  - `git-hooks.nix`: the commit hooks, run by prek.
  - `checks.nix`: the flake checks `formatting`, `file-size`, `duplication`,
    `secrets`, `renovate`, `pipeline`, `scripts`, `docs`, `relay-image-index`, and `relay` and `relay-image`, which start the module and the container in a VM.
  - `duplication.nix`, `secrets.nix`: the jscpd and trufflehog scans of the hooks and the checks.
  - `docs.nix`, `java.nix`, `stack.nix`: the website, JDK and Gradle, the processes of the test stack (Linux only).
  - `relay.nix`, `relay-module.nix`, `relay-image.nix`: the package, the NixOS module and the container image of the relay. After an update of a
    library, `scripts/update-relay-lock.sh` writes `relay-deps.json`.
- `dev/stack/`: configuration of the test stack. `authelia.yml` is a Go template, not plain YAML.
- `scripts/`: the checks, the release, `e2e.sh` and the scripts that `nix/stack.nix`
  reads. `scripts/tests/` has their tests, which the flake check `scripts` runs.
- `.jscpd.json`: the limits and excludes of the duplication scan. Its key `//` has the reasons.
- `fdroid/`: the metadata of the F-Droid repository, which `scripts/build-fdroid-repo.sh` builds.
- `docs/`: `spec.md`, `specs/`, and a Starlight project with the user documentation in `docs/src/content/docs/`.
- `.github/workflows/`: `ci.yml` is the pipeline of section 7.6, from the flake checks
  to the signed release. `docs.yml` publishes the documentation and the F-Droid repository.
  `gradient-worker.yml` runs Gradient builds. `.github/enable-triggers.patch` has the applied triggers of `ci.yml`.

### New modules

To add a module, list it in `settings.gradle.kts` and in the graph in section 4.3, which an
architecture test reads. Apply `dragoneye.android.library`, `dragoneye.android.feature` or
`dragoneye.jvm.library`. Its package follows its path.

## Names

- The app is **DragonEye**. The application ID is `org.dr460nf1r3.dragoneye` for the flavor `full`, and the
  flavor `foss` has the suffix `.foss`.
- Environment variables are `DRAGONEYE_*`.

## Commands

```sh
nix develop             # JDK, Gradle, Android SDK, linters, installs the git hooks
nix fmt                 # treefmt: nix, kotlin, shell, actions, prettier
nix flake check         # formatting, file sizes, duplicated code, secrets, Renovate, documentation
gradle check            # compiler, detekt, ktlint, Android Lint, tests, coverage, dependencies
gradle :app:assembleFullDebug :app:assembleFossDebug
gradle recordRoborazziFullDebug     # accept screenshots of app, recordRoborazziDebug for a library
nix run .#emulator      # start Android with a device in .dev/avd, or a watch with `-- wear`
nix run .#stack         # start the test stack
nix run .#stack-test    # start the test stack, run the smoke test, stop it
with-stack gradle stackTest         # the same for the integration tests, in the shell
```

- Run `gradle` in the development shell. There is no Gradle wrapper, because a
  wrapper downloads its own Gradle instead of the one that nix pins.
- To run a single flake check, use `nix build .#checks.x86_64-linux.<name>`.
- New files must be `git add`ed before nix sees them.
- The commit hooks are `convco`, `trufflehog`, `treefmt`, `jscpd` and
  `file-size`. The push hook `branch-name` needs a branch such as `feat/...` or `fix/...`. `nix develop` and direnv install them. Do not bypass them with `--no-verify`.
- trufflehog also refuses fake credentials. Exempt one with a `trufflehog:ignore`
  comment on the same line.
- The emulator needs KVM. Cloud containers and CI runners may not have it.
- `release` in the development shell runs `scripts/release.sh`, which writes the
  `versionName` line in `app/build.gradle.kts`. The `versionCode` is calculated
  from it.

## Skills

Invoke the matching skill with the Skill tool before you start the work:

| Work                                                                | Skill                                        |
| ------------------------------------------------------------------- | -------------------------------------------- |
| Android UI: a screen, a composable, a theme, motion                 | `mobile-design-skills:mobile-design-android` |
| Kotlin code for the app or the relay                                | `kotlinsense:kotlin-android-patterns`        |
| An error or warning from the Kotlin language server or the compiler | `kotlinsense:kotlin-diagnostics`             |
| Documentation prose                                                 | `technical-voice:technical-voice`            |

- Where a skill and `docs/spec.md` disagree, the specification wins. Report the
  conflict.
- A subagent does not inherit skills. The brief of each subagent names the skills
  to invoke, and the report of each subagent names the skills it invoked.

See [section 9.4](docs/spec.md#94-skills) of the specification.

## Done means

- Work is test-driven. The test exists before the code and fails first for the
  correct reason.
- Code alone is never accepted as proof that something works. Proof is a real run
  of a test, with its output. This includes configuration, nix files and the test
  stack.
- Keep coverage high, but do not add tests of no value. A test has value when it
  can fail for a defect that a user or an operator can meet.
- Do not skip, disable or weaken a test to make a check pass.
- A user-visible feature is not done without a user docs page in `docs/src/content/docs/`
  that is listed in `docs/sidebar.mjs`, with a linked screenshot (section 9.3). Describe only what exists.

## Rules for every change

- Source files stay at or under 400 lines (`scripts/check-file-size.sh`). Split
  a longer file. `.file-size-allow` can list files that are still being split,
  and that list may only shrink.
- Do not duplicate code. jscpd scans the whole tree and fails on each clone.
  Extract the shared part instead of raising the limits in `.jscpd.json`.
- A UI component that a second place needs goes into `core:ui`. detekt refuses a direct use of Material in a feature.
- When the same mistake occurs two times, add a check that makes it impossible. Its message names the correction.
- An exception to a rule goes into the configuration file of the tool, with a
  comment that gives the reason. There are no baseline files.
- Comments say why, and only when the code cannot show it. `TODO`, `HACK`,
  `FIXME` and `workaround` comments are not permitted.
- No semicolons in comments or prose.
- Invoke the `technical-voice:technical-voice` skill before you write or edit
  documentation prose. This applies to `README.md`, `AGENTS.md` and `docs/`.
- Commit messages are conventional commits. A hook refuses other messages.
- This file stays under 150 lines. It is a map, not a manual.

Section 8 of the specification also has rules for Kotlin code. `gradle check`
enforces them.
