# DragonEye

DragonEye will be an Android app that shows and operates a self-hosted Prometheus, Grafana and Alertmanager stack. As of December 2026 there is no app yet. This repository contains the specification, the development environment and a local test stack.

## Quick start

You need [Nix](https://nixos.org/download/) with the `nix-command` and `flakes` features enabled. To enter the development shell, run the following command in the repository:

```sh
nix develop
```

If you use direnv, run `direnv allow` once instead. The shell also installs the git hooks. The first start downloads the Android SDK with the emulator and a system image, which needs about 11 GiB of disk space on x86_64 Linux.

The other commands do not need the development shell:

| Command                | Purpose                                                                        |
| ---------------------- | ------------------------------------------------------------------------------ |
| `nix fmt`              | Format all files.                                                              |
| `nix flake check`      | Check formatting, file sizes, duplicated code and secrets, and build the book. |
| `nix run .#stack`      | Start the test stack.                                                          |
| `nix run .#stack-test` | Start the test stack, run the smoke test and stop the test stack.              |

The test stack runs on Linux only. See [Development environment and test stack](docs/src/development.md) for the service URLs and the test users.

## Documentation

- [Specification](docs/spec.md)
- [User documentation](docs/src/SUMMARY.md), an mdBook project
- [Notes for agents](AGENTS.md)
