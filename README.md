# DragonEye

DragonEye is an Android app for a self-hosted Prometheus, Grafana and Alertmanager stack. As of December 2026 it signs in to Grafana, shows dashboards with native panels, acknowledges and silences alerts, runs PromQL queries, and notifies of new alerts through FCM, UnifiedPush or polling. It has widgets, a Quick Settings tile and app shortcuts. See [Install and update](docs/src/install.md) to get the app.

This repository contains the app, the specification, the development environment and a local test stack.

## Quick start

You need [Nix](https://nixos.org/download/) with the `nix-command` and `flakes` features enabled. To enter the development shell, run the following command in the repository:

```sh
nix develop
```

If you use direnv, run `direnv allow` once instead. The shell also installs the git hooks. The first start downloads the Android SDK with the emulator and a system image, which needs about 11 GiB of disk space on x86_64 Linux.

Run `gradle` in the development shell. There is no Gradle wrapper.

| Command                                                | Purpose                                                       |
| ------------------------------------------------------ | ------------------------------------------------------------- |
| `gradle check`                                         | Run the tests and all checks of the Kotlin code.              |
| `gradle :app:assembleFullDebug :app:assembleFossDebug` | Build the debug APKs of both flavors in `app/build/outputs/`. |

The other commands do not need the development shell:

| Command                | Purpose                                                                                                                            |
| ---------------------- | ---------------------------------------------------------------------------------------------------------------------------------- |
| `nix fmt`              | Format all files.                                                                                                                  |
| `nix flake check`      | Check formatting, file sizes, duplicated code, secrets and the Renovate configuration, build the book, and test the relay in a VM. |
| `nix run .#stack`      | Start the test stack.                                                                                                              |
| `nix run .#stack-test` | Start the test stack, run the smoke test and stop the test stack.                                                                  |
| `nix run .#emulator`   | Start Android in the emulator.                                                                                                     |
| `nix build .#relay`    | Build the relay as a Nix package. The flake also has a NixOS module for it.                                                        |

The test stack runs on Linux only. To run the integration tests against it, use `with-stack gradle stackTest` in the development shell. See [Development environment and test stack](docs/src/development.md) for the service URLs and the test users.

Renovate reads `renovate.json` and `gradle/libs.versions.toml` and proposes updates for the versions in the catalog. The pipeline starts for each pull request, for each push to `main` and for each version tag.

## Documentation

- [Specification](docs/spec.md)
- [User documentation](docs/src/SUMMARY.md), an mdBook project
- [Install and update](docs/src/install.md)
- [Notes for agents](AGENTS.md)

## License

DragonEye is licensed under the GNU General Public License, version 3 or any later version. See [LICENSE](LICENSE) for the text.

Some files are ported from Grafana and uPlot and stay under their own licenses. [NOTICE.md](NOTICE.md) lists them. Because a part of this code is under the AGPL-3.0-only, the app as a whole is distributed under the terms of the GNU Affero General Public License, version 3.
