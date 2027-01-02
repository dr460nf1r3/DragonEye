---
title: Relay
---

Alertmanager forgets an alert soon after it ends. The relay is a small service
that stores each alert, so the app can show the alert history. It also wakes the
phones that register with it when an alert starts or ends, through
[UnifiedPush](unifiedpush.md) or through [Firebase Cloud Messaging](fcm.md) (FCM) of
Google. The app registers the phone when a profile has the URL of the relay and the
token of a [user](#users). You do not need to run the relay for the other parts of the app. Without
it, the app has no alert history, and it only
[asks for new alerts at intervals](background-updates.md#polling).

## Requirements

- A Java runtime, version 21 or later
- An Alertmanager that can reach the relay over HTTP
- A reverse proxy with TLS, because the app only connects over HTTPS and the
  relay itself only speaks HTTP

The relay needs its own host name or port. The app refuses a relay URL with the
same host and port as Grafana, also if the path is different.

On NixOS you do not need the steps below, see [NixOS](#nixos). To run the relay with Docker, see
[Container](#container). The image has its own Java runtime.

## Installation

Each release has the archive `dragoneye-relay-<version>.tar.gz`, which contains the
relay and all libraries. Compare its checksum with the file `SHA256SUMS` of the release
first, see [Check a downloaded file](install.md#check-a-downloaded-file). Then extract the
archive on the server:

```sh
tar -xzf dragoneye-relay-<version>.tar.gz -C /opt
```

The relay is now in the directory `/opt/dragoneye-relay`. To build the archive yourself, run
`gradle :relay:distTar` in the [development shell](development.md), which creates
`relay/build/distributions/dragoneye-relay.tar.gz`. To update the relay, stop it,
delete this directory and extract the new archive. The history is in another directory.
Make a [backup](#backup) before the update, because an older relay does not open a
database that a newer one changed.

## Secrets

Alertmanager sends the webhook secret with each alert. Without it, anybody who can
reach the relay could write to the history. The tokens of the app are not in a file, see
[Users](#users).

Create a system user and generate the webhook secret:

```sh
useradd --system --user-group dragoneye-relay
install -d -m 750 -g dragoneye-relay /etc/dragoneye-relay
umask 027
openssl rand -hex 32 >/etc/dragoneye-relay/webhook-secret
chgrp dragoneye-relay /etc/dragoneye-relay/*
```

The relay does not start if the secret has less than 32 characters or if each user of the
machine can read or write the file.

To replace the secret, write a new file, restart the relay and change the copy that
Alertmanager reads.

## Configuration

The relay reads environment variables. If a value is missing or wrong, it does
not start, and the message names the variable.

| Variable                                   | Default     | Content                                                   |
| ------------------------------------------ | ----------- | --------------------------------------------------------- |
| `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE`      | required    | File with the webhook secret                              |
| `DRAGONEYE_RELAY_DATABASE`                 | required    | Path of the SQLite file, which the relay makes            |
| `DRAGONEYE_RELAY_HOST`                     | `127.0.0.1` | Address to listen on                                      |
| `DRAGONEYE_RELAY_PORT`                     | `9095`      | Port to listen on                                         |
| `DRAGONEYE_RELAY_RETENTION_DAYS`           | `30`        | Days until an alert is deleted after its end              |
| `DRAGONEYE_RELAY_ALERTMANAGER_URL`         | not set     | URL of Alertmanager, for example `http://127.0.0.1:9093`  |
| `DRAGONEYE_RELAY_MAX_DEVICES`              | `100`       | Devices of all users, up to 1000                          |
| `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`     | `10`        | Devices of one user, up to 1000                           |
| `DRAGONEYE_RELAY_GROUPS_FILE`              | not set     | File with the [groups](#groups)                           |
| `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`        | not set     | File with a [shared token](#change-from-the-shared-token) |
| `DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE` | not set     | File with the key of the service account, see [FCM](#fcm) |
| `DRAGONEYE_RELAY_FCM_APP_FILE`             | not set     | The `google-services.json` of your Firebase project       |

It is recommended to set `DRAGONEYE_RELAY_ALERTMANAGER_URL`. Alertmanager sends no
notification for a silenced alert, and an acknowledged alert is silenced too.
Without this URL, an alert that ends during a silence stays open in the history,
and an alert that starts and ends during a silence is missing. With it, the relay
compares its history with Alertmanager every 15 seconds. The relay cannot log in to
Alertmanager, so the URL must work without a password.

If an alert fires for longer than the retention time and you do not set the URL,
`repeat_interval` in Alertmanager must be shorter than the retention time.
Otherwise the relay deletes the alert while it fires.

### systemd

This unit starts the relay as the user `dragoneye-relay` and keeps the database in
`/var/lib/dragoneye-relay`. The database contains the labels and annotations of
your alerts, the push addresses of the devices and the key that signs the push
messages. `UMask` hides it from other users.

```ini
[Unit]
Description=DragonEye relay
After=network.target

[Service]
ExecStart=/opt/dragoneye-relay/bin/dragoneye-relay
User=dragoneye-relay
Group=dragoneye-relay
StateDirectory=dragoneye-relay
UMask=0077
Restart=on-failure
Environment=DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE=/etc/dragoneye-relay/webhook-secret
Environment=DRAGONEYE_RELAY_DATABASE=/var/lib/dragoneye-relay/history.db
Environment=DRAGONEYE_RELAY_ALERTMANAGER_URL=http://127.0.0.1:9093

[Install]
WantedBy=multi-user.target
```

Save it as `/etc/systemd/system/dragoneye-relay.service` and start it:

```sh
systemctl daemon-reload
systemctl enable --now dragoneye-relay
```

The start script looks for `java` in the `PATH`. If the log has the line
`ERROR: JAVA_HOME is not set and no 'java' command could be found in your PATH`, add
the directory of the Java runtime to the unit, for example with
`Environment=JAVA_HOME=/usr/lib/jvm/java-21-openjdk`.

The unit, the script for the users, the commands for the secret, the Caddy example and the
restore of a backup on this page are tested on NixOS, with a certificate that Caddy signs itself. They
are not tested on another distribution, where the path of the
Java runtime and the options of `useradd` can be different.

The commands for the users need the user and the database of the unit. This script has
both. Save it as `/usr/local/sbin/dragoneye-relay-user` and make it executable:

```sh
#!/bin/sh
export DRAGONEYE_RELAY_DATABASE=/var/lib/dragoneye-relay/history.db
umask 077
exec setpriv --reuid dragoneye-relay --regid dragoneye-relay --clear-groups \
  /opt/dragoneye-relay/bin/dragoneye-relay user "$@"
```

If the unit has `DRAGONEYE_RELAY_GROUPS_FILE`, `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER` or
`JAVA_HOME`, also export it in the script.

### Alertmanager

Add the relay as a webhook to the receiver that gets your alerts. Keep
`send_resolved` on, because the relay otherwise does not get the end of an alert.

```yaml
receivers:
  - name: default
    webhook_configs:
      - url: http://127.0.0.1:9095/api/v1/webhook/alertmanager
        send_resolved: true
        http_config:
          authorization:
            credentials_file: /etc/alertmanager/relay-webhook-secret
```

Alertmanager must be able to read the file, so give it a copy of the webhook secret
with its own owner. An alert that no route sends to this receiver only gets into
the history if you set `DRAGONEYE_RELAY_ALERTMANAGER_URL`.

The relay refuses a webhook of more than 5 MiB, which is several thousand alerts in one
group, and Alertmanager does not send it again. If your groups are that large, add more
labels to `group_by`. Do not set `max_alerts` in the webhook, because the relay does not
know about the alerts that Alertmanager then leaves out.

### Reverse proxy

Forward the host name of the relay to its port. For example, in Caddy:

```
relay.example.org {
	reverse_proxy 127.0.0.1:9095
}
```

Do not put forward-auth in front of the relay. The app sends the token of the user and
cannot use a login page.

### Push messages

The relay sends a push message to the registered devices when Alertmanager sends an
alert that their [filter](#filter) permits. The message has the fingerprints of the alerts and no label. If a push server
or Google says that a device is gone, the relay removes the device. If there is no
answer, the relay tries again for about 10 minutes. The alerts that come in the meantime
wait in the same message, and a new alert starts the next try at once.

When you stop the relay, it does not finish the messages that it is sending or that wait
for another try, and they are lost. Alertmanager already has its answer for them, so the
phone only hears of such an alert when Alertmanager repeats it after `repeat_interval` or
when the alert ends.

A device is a profile on a phone. If the user or the relay has no place for a new device,
the relay refuses it, and the app shows _Too many devices_. The app registers once a day, and the relay deletes a device
that did not register for 30 days. A phone that was off for longer registers again when
you open the app.

#### UnifiedPush

UnifiedPush needs no configuration. The relay encrypts each message for the phone,
and it makes the key that signs the messages at its first start.

The relay must be able to reach the push server over HTTPS. If the certificate of
the push server is from your own certificate authority, add it to a trust store and
give the path to the relay. Otherwise the relay does not send a message, and the log
says `A push service did not take a message`. The trust store replaces the
one of Java, so start with a copy if some of the push servers have a public
certificate:

```sh
cp "$JAVA_HOME/lib/security/cacerts" /etc/dragoneye-relay/push-trust.p12
keytool -importcert -noprompt -alias push -file ca.crt \
  -keystore /etc/dragoneye-relay/push-trust.p12 -storepass changeit
```

Then add this line to the unit:

```ini
Environment=JAVA_OPTS=-Djavax.net.ssl.trustStore=/etc/dragoneye-relay/push-trust.p12
```

#### FCM

FCM needs a Firebase project of your own, because the key that sends the messages can
reach each phone of its project. Google can read the messages, so it sees the
fingerprints, which are hashes of the labels, and the time of each alert.

1. In the [Firebase console](https://console.firebase.google.com/), create a project
   and add an Android app with the package name `org.dr460nf1r3.dragoneye`.
2. Download the `google-services.json` of the app.
3. Open the tab _Service accounts_ in the settings of the project and generate a new
   private key. This downloads a second JSON file.

The key of the third step belongs to the account of the Firebase Admin SDK, which can
do more than send messages. If you want to limit it, create another service account in
the Google Cloud console with the role `roles/firebasecloudmessaging.admin` and use its
key instead.

Copy both files to the server. The key is a secret, and the relay does not start if
each user of the machine can read or write its file. The `google-services.json` is not
a secret, because the relay gives its values to the app.

```sh
install -m 640 -g dragoneye-relay service-account.json /etc/dragoneye-relay/fcm-service-account.json
install -m 644 google-services.json /etc/dragoneye-relay/google-services.json
```

Then delete the downloaded copy of the key and add these lines to the unit:

```ini
Environment=DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE=/etc/dragoneye-relay/fcm-service-account.json
Environment=DRAGONEYE_RELAY_FCM_APP_FILE=/etc/dragoneye-relay/google-services.json
```

The relay does not start if only one of the variables is set or if the files are from
different projects. It also does not start if a value in `google-services.json` cannot
be correct, for example an API key that does not start with `A` or does not have 39
characters. It must be able to reach `fcm.googleapis.com` and
`oauth2.googleapis.com` over HTTPS. If you use a trust store of your own, it also needs
the public certificates of Java.

To replace the key, generate a new one, replace the file, restart the relay and delete
the old key in the Google Cloud console.

## Users

Each person needs a user of the relay with a token. A user has nothing to do with the
users of Grafana. The commands below run as root while the relay runs, and a change
applies at once. The first start of the relay makes the database, so start the relay
before you add a user.

```sh
umask 077
dragoneye-relay-user add anna >anna.token
```

This writes the token of the new user to the file. The relay only stores a hash of the
token and cannot show it again. Give the token to the person over a safe way and delete
the file. The person enters it as [relay token](profiles.md#relay) in the profile.
Without the redirection, the token is on the terminal. A name has up to 64 letters,
digits, or the characters `.`, `_`, `@` and `-`.

:::caution
Never use a Grafana password or token at the relay. The relay does not need
a login of Grafana, and the app never sends one to it.
:::

`dragoneye-relay-user list` shows the users:

```
NAME    LOGIN   GROUPS    MATCHERS             DEVICES  LAST REQUEST
shared  shared  -         -                    0/100    -
anna    token   database  severity="critical"  2/10     2026-12-27T14:05:00Z
```

The relay writes the time of the last request once per minute at most. The user `shared`
always exists, see [Change from the shared token](#change-from-the-shared-token).

To give a user a new token, for example after the loss of a phone, run
`dragoneye-relay-user token anna >anna.token`. The old token is not valid any longer and
the relay forgets the devices of the user. Each phone registers again when the person
enters the new token.

To remove a user, run `dragoneye-relay-user remove anna`. This also removes the token and
all devices of the user. The relay sends no message to them after that, also if one was
waiting for another try. A message that is already on its way to a push service can still
arrive. The app keeps the notifications and the history that it has on the screen.

A user can send 120 requests per minute. After that, the relay answers with the status
429, and the app tries it again later.

### Groups

A group limits several users to the same alerts. The groups are in a JSON file, in which
each group has a list of matchers in the notation of Alertmanager:

```json
{
  "database": ["team=\"db\"", "severity=~\"critical|warning\""],
  "admins": []
}
```

A member gets an alert if it matches all matchers of the group. An empty list permits all
alerts. Save the file as `/etc/dragoneye-relay/groups.json`, add
`Environment=DRAGONEYE_RELAY_GROUPS_FILE=/etc/dragoneye-relay/groups.json` to the unit and
restart the relay. A change of the file also needs a restart. The relay does not start if
a matcher is not valid.

The error is in the log of the relay, for example
`DRAGONEYE_RELAY_GROUPS_FILE: matcher 2 of group 3 is not valid`. The log never has the name
of a group or a matcher, so the error only has their positions in the file, counted from 1.
To see the group and its matchers, run the following command with the number of the group:

```sh
jq --argjson group 3 'to_entries[$group - 1]' /etc/dragoneye-relay/groups.json
```

`the matchers of group 3 are too many or too long` means that the group has more than 50
matchers, that a label name or a value has more than 1,000 characters, or that its regular
expressions are too large. The NixOS module writes the groups in alphabetical order, so
group 1 is the first one of the alphabet.

Then name the groups of a user:

```sh
dragoneye-relay-user limit anna --group database --matcher 'severity="critical"'
```

`--group` and `--matcher` can occur more than once. They replace the list that the user
has, and `--no-groups` and `--no-matchers` make it empty. `--max-devices 3` changes the
limit of devices for this user, and `--max-devices default` goes back to
`DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`. `add` has the same options, so a new user can have
limits from the start.

:::caution
If you remove a group from the file, its members do not get all alerts, but
no alerts of this group. A user without another group gets no alert at all. At its start,
the relay writes the ID of such a user to the log.
:::

### Filter

A user gets an alert if all of these conditions are true:

- The alert matches all matchers of the user.
- The user has no group, or the alert matches all matchers of one of the groups.
- The alert matches all matchers that the person set for this phone in the
  [notification settings](notification-settings.md#alert-filter).

The first two also limit the alert history. The person can only remove alerts with the
third one, and it does not change the history.

The list can have 50 matchers. The relay also refuses regular expressions that need much
memory, such as `x{1000}` several times.

:::note
The filter of the relay does not limit Grafana. A person who can sign in to
Grafana sees the alerts there, and in the app as well, if the role of the person permits
it.
:::

### Change from the shared token

A relay from before the users has one access token for all phones. After the update,
the devices of this token belong to the user `shared`, and nothing changes for the phones
as long as `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE` is set. The user `shared` gets all alerts and
has no limit of requests. You can give it limits like each other user.

1. Make a [backup](#backup) and update the relay.
2. Add a user for each person, who then replaces the token in the profile. This moves the
   phone from `shared` to the new user.
3. When `dragoneye-relay-user list` shows no device of `shared` any longer, run
   `dragoneye-relay-user remove shared`.
4. Remove `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE` from the unit, delete the file and restart
   the relay.

After the third step, the relay refuses the shared token, also if its file is still there.
There is no command to add `shared` again.

An app from before this change also works with the token of a user, but it does not have the
filter for a phone. A new app works with an older relay. The phone then applies its filter
itself.

## NixOS

The flake of DragonEye has a package and a module for the relay. The package contains
its own Java runtime. Add the flake to the inputs of your system and import the module:

```nix
{
  inputs.dragoneye.url = "github:dr460nf1r3/dragoneye";

  outputs = { nixpkgs, dragoneye, ... }: {
    nixosConfigurations.server = nixpkgs.lib.nixosSystem {
      modules = [
        dragoneye.nixosModules.relay
        {
          services.dragoneye-relay = {
            enable = true;
            webhookSecretFile = "/etc/dragoneye-relay/webhook-secret";
            alertmanagerUrl = "http://127.0.0.1:9093";
            groups.database = [ ''team="db"'' ];
          };
        }
      ];
    };
  };
}
```

By default, your system builds the relay from the source. The binary cache of the project has
the package of each release after 0.4.0 for x86_64. To download it instead, add the cache to
the configuration of your system:

```nix
{
  nix.settings = {
    extra-substituters = [ "https://public.gradient.ci/cache/dr460nf1r3" ];
    extra-trusted-public-keys = [
      "public.gradient.ci-dr460nf1r3:wi7zM1kLtyeSSg7jyrHIHdnQJY4ZKuYTcySWfhTOnk8="
    ];
  };
}
```

Nix uses the cache after the next rebuild of the system, so add it before you enable the relay. The
cache only has releases. Add the version to the address of the input, for example
`github:dr460nf1r3/dragoneye/<version>`, and do not set `inputs.nixpkgs.follows` for it. With another
commit or another nixpkgs, Nix finds no package in the cache and builds the relay.

The module creates the user, starts the service `dragoneye-relay` and keeps the database
in `/var/lib/dragoneye-relay`. It also installs the command `dragoneye-relay-user`, which
manages the [users](#users) and needs root. The module does not create the webhook secret,
the reverse proxy or the receiver of Alertmanager. It has no option for the token of a
user, because the token would then be in the Nix store.

| Option                   | Default                               | Variable                                   |
| ------------------------ | ------------------------------------- | ------------------------------------------ |
| `webhookSecretFile`      | required                              | `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE`      |
| `accessTokenFile`        | not set                               | `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`        |
| `groups`                 | none                                  | `DRAGONEYE_RELAY_GROUPS_FILE`              |
| `database`               | `/var/lib/dragoneye-relay/history.db` | `DRAGONEYE_RELAY_DATABASE`                 |
| `host`                   | `127.0.0.1`                           | `DRAGONEYE_RELAY_HOST`                     |
| `port`                   | `9095`                                | `DRAGONEYE_RELAY_PORT`                     |
| `retentionDays`          | `30`                                  | `DRAGONEYE_RELAY_RETENTION_DAYS`           |
| `maxDevices`             | `100`                                 | `DRAGONEYE_RELAY_MAX_DEVICES`              |
| `maxDevicesPerUser`      | `10`                                  | `DRAGONEYE_RELAY_MAX_DEVICES_PER_USER`     |
| `alertmanagerUrl`        | not set                               | `DRAGONEYE_RELAY_ALERTMANAGER_URL`         |
| `fcm.serviceAccountFile` | not set                               | `DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE` |
| `fcm.appFile`            | not set                               | `DRAGONEYE_RELAY_FCM_APP_FILE`             |
| `jvmOptions`             | none                                  | `JAVA_OPTS`                                |

The options for files take a path as a string. Do not write the content of a secret into
the configuration, because each user of the machine can read the Nix store. systemd reads
the files as root and gives a copy to the relay, so the files can belong to root and have
the mode 600. If a file does not exist, the service does not start, and
`systemctl status dragoneye-relay` shows `status=243/CREDENTIALS`. After you replace a
secret, restart the service.

A trust store for [UnifiedPush](#unifiedpush) is an entry of `jvmOptions`. The service
cannot read files in `/home` and `/root`.

## Container

Each release has a container image for amd64 and arm64 at `ghcr.io/dr460nf1r3/dragoneye-relay`. The
tag is the version of the release, and `latest` is the newest release. The image contains the relay
and its own Java runtime, and it has no shell. The relay runs as the user and group 65532 and
needs no capabilities.

Create a directory for the relay and save the following as `compose.yaml` in it. Replace
`<version>` with the version of the release:

```yaml
services:
  relay:
    image: ghcr.io/dr460nf1r3/dragoneye-relay:<version>
    restart: unless-stopped
    read_only: true
    cap_drop: [ALL]
    security_opt: ["no-new-privileges:true"]
    tmpfs: [/tmp]
    ports: ["127.0.0.1:9095:9095"]
    environment:
      DRAGONEYE_RELAY_ALERTMANAGER_URL: http://alertmanager:9093
    volumes: ["history:/var/lib/dragoneye-relay"]
    secrets: [webhook-secret]

secrets:
  webhook-secret:
    file: ./webhook-secret

volumes:
  history:
```

Then create the webhook secret as root. The relay must be able to read the file, and it does not
start if each user of the machine can:

```sh
umask 077
openssl rand -hex 32 >webhook-secret
chown 65532:65532 webhook-secret
```

Start the relay:

```sh
docker compose up --detach
```

To check that the image is from the pipeline of this project, run
`gh attestation verify oci://ghcr.io/dr460nf1r3/dragoneye-relay:<version> --repo dr460nf1r3/dragoneye`
with the [GitHub CLI](https://cli.github.com/).

If the container restarts again and again, `docker compose logs relay` has the reason.

The [variables](#configuration) are the same as without a container, and you can add them to
`environment`. The image has other defaults for three of them:

| Variable                              | Default in the image                  |
| ------------------------------------- | ------------------------------------- |
| `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE` | `/run/secrets/webhook-secret`         |
| `DRAGONEYE_RELAY_DATABASE`            | `/var/lib/dragoneye-relay/history.db` |
| `DRAGONEYE_RELAY_HOST`                | `0.0.0.0`                             |

A variable whose name ends with `_FILE` takes a path in the container. Add the file to `secrets` in the
same way as the webhook secret, and give it the same owner if it is a secret.

In a container, `127.0.0.1` is the container itself. `http://alertmanager:9093` works if
Alertmanager is a service with this name in the same Compose project, and Alertmanager then sends its
[webhooks](#alertmanager) to `http://relay:9095/api/v1/webhook/alertmanager`. The port is only
open for the machine itself, which is enough for a [reverse proxy](#reverse-proxy) on it.

### Users of the container

The command `dragoneye-relay-user` does not exist in the image. Run `java @/relay user` in the
container instead, with the arguments that [Users](#users) describes:

```sh
umask 077
docker compose exec -T relay java @/relay user add anna >anna.token
```

### Backup of the container

This copies the directory with the database to `relay-backup`, which must not exist yet. The relay
has to stop for the copy:

```sh
docker compose stop relay
docker compose cp relay:/var/lib/dragoneye-relay relay-backup
docker compose start relay
```

To restore the backup, delete the volume and copy the directory to a new one:

```sh
docker compose down --volumes
docker compose create relay
docker compose cp --archive relay-backup/. relay:/var/lib/dragoneye-relay
docker compose start relay
```

:::caution
`docker compose down --volumes` deletes all volumes of the Compose project, also those of other services
in the same file.
:::

### Certificate authority of the push server

If the certificate of the [push server](#unifiedpush) is from your own certificate authority, make a trust
store with the `keytool` of the image. The file `ca.crt` has the certificate of the authority:

```sh
docker compose cp relay:/java/lib/security/cacerts push-trust.p12
docker compose run --rm --no-deps --user "$(id -u):$(id -g)" --volume "$PWD:/work" --entrypoint keytool relay \
  -importcert -noprompt -alias push -file /work/ca.crt -keystore /work/push-trust.p12 -storepass changeit
chmod 644 push-trust.p12
```

Then save the following as `compose.override.yaml` next to `compose.yaml` and run
`docker compose up --detach` again. Compose merges both files. The image reads the options for Java from
`JDK_JAVA_OPTIONS` instead of `JAVA_OPTS`:

```yaml
services:
  relay:
    environment:
      JDK_JAVA_OPTIONS: -Djavax.net.ssl.trustStore=/etc/push-trust.p12
    volumes: ["./push-trust.p12:/etc/push-trust.p12:ro"]
```

## Check the installation

The first command shows that the relay runs, the second one reads the alerts of the
last hour with the token of a user:

```sh
curl https://relay.example.org/api/v1/health
curl --header @<(printf 'Authorization: Bearer %s' "$(<anna.token)") \
  --json "$(jq -n '{range: {start: (now - 3600 | todate), end: (now | todate)}}')" \
  https://relay.example.org/api/v1/history/query
```

The status shows whether webhooks arrive. It also needs a token:

```sh
curl --header @<(printf 'Authorization: Bearer %s' "$(<anna.token)") \
  https://relay.example.org/api/v1/status
```

```json
{
  "version": "0.1.0",
  "startedAt": "2026-12-27T06:00:00Z",
  "lastWebhookAt": "2026-12-27T06:01:00Z",
  "devices": 2
}
```

`devices` is the number of registered devices of the user of the token. A phone counts once for each profile
that uses this relay, and a profile without notifications does not count.

`lastWebhookAt` is the time of the last webhook that the relay stored. The relay
keeps this time only in memory, so `lastWebhookAt` is missing after a restart until
the next webhook arrives. A webhook with a wrong secret does not change it, and the
comparison with Alertmanager does not change it either. If no alert starts or ends,
Alertmanager only sends a webhook after `repeat_interval`, so an old time alone is
not an error.

If a background task of the relay fails, the status also has `failingTasks` with the
names of the tasks. `comparison` is the comparison with Alertmanager, and `cleanup`
deletes old alerts and devices. The relay tries the comparison again after 15 seconds
and the cleanup after one hour. An Alertmanager that does not answer is only in the
log. `/api/v1/health` does not show a task that fails.

If `lastWebhookAt` is missing or the history stays empty, look at the log of the
relay:

- `Refused a webhook, because the secret is missing or wrong`: Alertmanager has
  another secret than the relay. Alertmanager does not repeat a refused webhook.
- `Refused a request of the app, because the token is missing or wrong`: enter the
  token in the app again. The user can also be removed or have a new token.
- `Alertmanager does not give its alerts`: the relay cannot reach
  `DRAGONEYE_RELAY_ALERTMANAGER_URL`, or the address needs a login.
- `The task cleanup fails` or `The task comparison fails`: the text after it is the error
  of SQLite, for example because the disk is full.

If the app or `curl` gets the status 503 with `The query takes too long`, the relay did
not find enough entries within 20 seconds. Use a shorter time range.

The relay answers a query with the status 400 if it has more than 50 matchers, if a matcher
is not valid, or if a label name or a value has more than 1,000 characters. The app shows
this as an error with the reason.

If the phones get no push message, look for these lines:

- `Refused a new device of the user`: the user has too many devices. The log only has the ID
  of the user, and the devices in `dragoneye-relay-user list` show who it is.
- `Refused a new device, because the relay has`: the relay has
  `DRAGONEYE_RELAY_MAX_DEVICES` devices.
- `has a group that DRAGONEYE_RELAY_GROUPS_FILE does not have`: the user gets no alert of
  this group. Correct the file or the groups of the user.
- `devices of the shared token get no messages`: the relay has no access token file, but
  phones still use the shared token.
- `A push service refused a message, status unknown`: the relay could not send the message
  at all, for example because it stored a wrong address of the push server. Register the
  phone again.

These lines are about FCM:

- `Google gives no access to the FCM service account`: Google does not know the key any
  more, for example because you deleted it, or the clock of the server is wrong.
- `A push service refused a message, status 403`: the service account cannot send
  messages, or the Firebase Cloud Messaging API is off in the project.
- `A push service refused a message, status 404`: FCM does not know the
  Firebase project.

If the history is empty and the log has none of the lines above, look at the log of
Alertmanager. It reports a webhook that did not reach the relay.

## Backup

The history, the users and the devices are in one SQLite database. The backup also contains the
key for the push messages, so protect it like the secrets. Do not copy the file while the relay runs,
because the newest entries can be in a second file. Use SQLite instead:

```sh
sqlite3 /var/lib/dragoneye-relay/history.db ".backup /root/history.db"
```

To restore it, stop the relay, replace the file and delete the two files that belong to
the old database:

```sh
install -m 600 -o dragoneye-relay -g dragoneye-relay /root/history.db /var/lib/dragoneye-relay/history.db
rm -f /var/lib/dragoneye-relay/history.db-wal /var/lib/dragoneye-relay/history.db-shm
```

Then start the relay again. The alerts since the backup are missing. If
`DRAGONEYE_RELAY_ALERTMANAGER_URL` is set, the alerts that still fire come back.
