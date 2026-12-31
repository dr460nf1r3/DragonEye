<div align="center">

<img src="docs/logo.svg" alt="The logo of DragonEye" width="128">

# DragonEye

Your self-hosted Prometheus, Grafana and Alertmanager stack on your phone.

[![Pipeline](https://github.com/dr460nf1r3/dragoneye/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/dr460nf1r3/dragoneye/actions/workflows/ci.yml)
[![Release](https://img.shields.io/github/v/release/dr460nf1r3/dragoneye?label=Release)](https://github.com/dr460nf1r3/dragoneye/releases/latest)
[![Android 16 or later](https://img.shields.io/badge/Android-16%2B-3ddc84?logo=android&logoColor=white)](docs/src/content/docs/install.md)
[![Translation](https://hosted.weblate.org/widget/dragoneye/svg-badge.svg)](https://hosted.weblate.org/engage/dragoneye/)
[![License: GPL-3.0-or-later](https://img.shields.io/badge/License-GPL--3.0--or--later-blue)](LICENSE)

[Install](docs/src/content/docs/install.md) · [Documentation](https://dr460nf1r3.github.io/dragoneye/) · [Changelog](CHANGELOG.md)

</div>

## Features

DragonEye shows and operates the stack from an Android phone. It needs Android 16 or later and Grafana 13.

- Sign in to Grafana with OIDC, with a user and password, or with the token of a service account.
- Show dashboards with native panels, variables, annotations and alert states, and add an annotation from the phone.
- Acknowledge, silence and filter the alerts of Alertmanager, and see when an alert fired in the past.
- Get a notification of a new alert through FCM, UnifiedPush or polling, and acknowledge or silence it from there.
- Run PromQL and LogQL queries, with a history and saved queries.
- Search the logs of a Loki data source.
- Show the scrape targets, the rules and the health of the services.
- Ask an AI model of your choice for the cause of a problem, and confirm the changes that it suggests. This is off by default.
- Keep the last alerts, silences and starred dashboards for a time without a connection.
- Show alerts, panel values and charts in widgets, and the alerts in a Quick Settings tile and on a watch with Wear OS.
- Lock the app with the fingerprint, the face or the screen lock of the phone.

Prometheus, Alertmanager and Loki are read through the data sources of Grafana, so the app needs only the address and the login of Grafana. The push notifications and the alert history need the [relay](docs/src/content/docs/relay.md), a small service that receives the alerts from Alertmanager.

The app has two flavors. `full` can use FCM and the watch. `foss` contains no Google libraries.

This repository contains the app, the watch app, the relay, the specification, the development environment and a local test stack.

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

| Command                | Purpose                                                                                                                                     |
| ---------------------- | ------------------------------------------------------------------------------------------------------------------------------------------- |
| `nix fmt`              | Format all files.                                                                                                                           |
| `nix flake check`      | Check formatting, file sizes, duplicated code, secrets and the Renovate configuration, build the documentation, and test the relay in a VM. |
| `nix run .#stack`      | Start the test stack.                                                                                                                       |
| `nix run .#stack-test` | Start the test stack, run the smoke test and stop the test stack.                                                                           |
| `nix run .#emulator`   | Start Android in the emulator.                                                                                                              |
| `nix build .#relay`    | Build the relay as a Nix package. The flake also has a NixOS module for it.                                                                 |

The test stack runs on Linux only. To run the integration tests against it, use `with-stack gradle stackTest` in the development shell. See [Development environment and test stack](docs/src/content/docs/development.md) for the service URLs and the test users.

Renovate reads `renovate.json` and `gradle/libs.versions.toml` and proposes updates for the versions in the catalog. The pipeline starts for each pull request, for each push to `main` and for each version tag.

## Documentation

- [Specification](docs/spec.md)
- [User documentation](docs/src/content/docs/index.md), a Starlight project
- [Install and update](docs/src/content/docs/install.md)
- [Notes for agents](AGENTS.md)

## License

DragonEye is licensed under the GNU General Public License, version 3 or any later version. See [LICENSE](LICENSE) for the text.

Some files are ported from Grafana and uPlot and stay under their own licenses. [NOTICE.md](NOTICE.md) lists them. Because a part of this code is under the AGPL-3.0-only, the app as a whole is distributed under the terms of the GNU Affero General Public License, version 3.
