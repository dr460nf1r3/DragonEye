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

The shell provides JDK 21, Gradle, the Android SDK, ktlint,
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

To check the formatting, the file sizes, duplicated code and secrets, and to build
this documentation, run:

```sh
nix flake check
```

Nix only sees files that git knows. If a check cannot find a new file, add the
file with `git add` first.

## Test stack

The test stack runs on Linux only, because nixpkgs marks a part of Authelia as
broken on macOS.

To start the test stack, run:

```sh
nix run .#stack
```

This starts Authelia, Caddy, Grafana, Prometheus, Alertmanager and
node_exporter. In the development shell, the same command is available as
`stack`.

| Command                   | Purpose                                                 |
| ------------------------- | ------------------------------------------------------- |
| `nix run .#stack`         | Start the test stack.                                   |
| `nix run .#stack -- info` | Print the service URLs, the users and the CA file.      |
| `nix run .#stack -- down` | Stop a test stack that runs in another terminal.        |
| `nix run .#stack-test`    | Start the stack, run the smoke test and stop the stack. |

### Service URLs

| Service      | URL                                            |
| ------------ | ---------------------------------------------- |
| Authelia     | `https://auth.127.0.0.1.sslip.io:8443`         |
| Grafana      | `https://grafana.127.0.0.1.sslip.io:8443`      |
| Prometheus   | `https://prometheus.127.0.0.1.sslip.io:8443`   |
| Alertmanager | `https://alertmanager.127.0.0.1.sslip.io:8443` |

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
| node_exporter | 9100 |

### Users

| User     | Group     | Password    |
| -------- | --------- | ----------- |
| `dragon` | `admins`  | `dragoneye` |
| `editor` | `editors` | `dragoneye` |
| `viewer` | `viewers` | `dragoneye` |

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
