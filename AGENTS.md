# DragonEye: notes for agents

DragonEye will be an Android app (Kotlin, Jetpack Compose) that shows and
operates a self-hosted Prometheus, Grafana and Alertmanager stack.
[docs/spec.md](docs/spec.md) is the specification. Read the sections that cover
your task before you start.

As of December 2026 there is no Gradle project and no Kotlin code. The
repository contains the specification, the development environment and the test
stack.

## Layout

- `flake.nix`: inputs, development shell, packages, apps and checks. The parts
  are in `nix/`. The `chaotic` input provides jscpd and does not follow our
  nixpkgs, because its binary cache only has builds with its own nixpkgs.
  - `android-sdk.nix`: platform, build tools, emulator and system image.
  - `devshell.nix`: the tools and environment variables of `nix develop`.
  - `formatter.nix`: treefmt. An exclude needs a comment with its reason.
  - `git-hooks.nix`: the commit hooks, run by prek.
  - `checks.nix`: the flake checks `formatting`, `file-size`, `duplication`,
    `secrets` and `docs`.
  - `duplication.nix`, `secrets.nix`: the jscpd and trufflehog scans that the
    hooks and the checks run.
  - `stack.nix`: the processes of the test stack, on Linux only.
- `dev/stack/`: configuration of the test stack. `authelia.yml` is a Go template,
  not plain YAML.
- `scripts/`: `check-file-size.sh`, `release.sh` and the scripts that
  `nix/stack.nix` reads.
- `.jscpd.json`: the limits and excludes of the duplication scan.
- `docs/`: `spec.md` and an mdBook project with the user documentation in
  `docs/src/`. The specification is not part of the book.
- `.github/workflows/`: `ci.yml` runs the flake checks and the smoke test of the
  test stack. `docs.yml` builds the book.

### Planned modules

None of these modules exist yet. See section 4.3 of the specification for their
content.

- `app`
- `core:auth`, `core:model`, `core:ui`
- `data:grafana`, `data:prometheus`, `data:alertmanager`
- `feature:dashboards`, `feature:alerts`, `feature:query`, `feature:settings`
- `push`, `relay`

## Names

- The app is **DragonEye**. The application ID is `org.dr460nf1r3.dragoneye`.
- Environment variables are `DRAGONEYE_*`.

## Commands

```sh
nix develop             # JDK, Gradle, Android SDK, linters, installs the git hooks
nix fmt                 # treefmt: nix, kotlin, shell, actions, prettier
nix flake check         # formatting, file sizes, duplicated code, secrets, book
nix run .#stack         # start the test stack
nix run .#stack-test    # start the test stack, run the smoke test, stop it
```

- To run a single check, use `nix build .#checks.x86_64-linux.<name>`.
- New files must be `git add`ed before nix sees them.
- The commit hooks are `convco`, `trufflehog`, `treefmt`, `jscpd` and
  `file-size`. `nix develop` and direnv install them. Do not bypass them with `--no-verify`.
- trufflehog also refuses fake credentials. Exempt one with a `trufflehog:ignore`
  comment on the same line.
- The emulator needs KVM. Cloud containers and CI runners may not have it.
- `release` in the development shell runs `scripts/release.sh`. It fails until
  `app/build.gradle.kts` exists, since that file will hold the version.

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
- A user-visible feature is not done without a user docs page under `docs/src/`
  that is listed in `SUMMARY.md`. Describe only what exists.

## Rules for every change

- Source files stay at or under 400 lines (`scripts/check-file-size.sh`). Split
  a longer file. `.file-size-allow` can list files that are still being split,
  and that list may only shrink.
- Do not duplicate code. jscpd scans the whole tree and fails on each clone.
  Extract the shared part instead of raising the limits in `.jscpd.json`.
- When the same mistake occurs two times, add a check that makes it impossible.
  The message of the check names the correction.
- An exception to a rule goes into the configuration file of the tool, with a
  comment that gives the reason. There are no baseline files.
- Comments say why, and only when the code cannot show it. `TODO`, `HACK`,
  `FIXME` and `workaround` comments are not permitted.
- No semicolons in comments or prose.
- Invoke the `technical-voice:technical-voice` skill before you write or edit
  documentation prose. This applies to `README.md`, `AGENTS.md` and `docs/`.
- Commit messages are conventional commits. A hook refuses other messages.
- This file stays under 150 lines. It is a map, not a manual.

Section 8 of the specification also has rules for Kotlin code. They apply from
the first Kotlin file.
