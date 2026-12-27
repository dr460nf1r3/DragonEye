# Relay

Alertmanager forgets an alert soon after it ends. The relay is a small service
that stores each alert, so the app can show the alert history. It also wakes the
phones that register with it when an alert starts or ends, through
[UnifiedPush](unifiedpush.md) or through [Firebase Cloud Messaging](fcm.md) (FCM) of
Google. The app registers the phone when a profile has the URL and the access token
of the relay. You do not need to run the relay for the other parts of the app. Without
it, the app has no alert history, and it only
[asks for new alerts at intervals](background-updates.md#polling).

## Requirements

- A Java runtime, version 21 or later
- An Alertmanager that can reach the relay over HTTP
- A reverse proxy with TLS, because the app only connects over HTTPS and the
  relay itself only speaks HTTP

The relay needs its own host name or port. The app refuses a relay URL with the
same host and port as Grafana, also if the path is different.

On NixOS you do not need the steps below, see [NixOS](#nixos).

## Installation

Each release has the archive `dragoneye-relay-<version>.tar.gz`, which contains the
relay and all libraries. As of December 2026 there is no release yet, so you have to
build the archive yourself in the [development shell](development.md):

```sh
gradle :relay:distTar
```

This creates `relay/build/distributions/dragoneye-relay.tar.gz`. If you use the archive
of a release, compare its checksum with the file `SHA256SUMS` of the release first.
Then extract the archive on the server:

```sh
tar -xzf dragoneye-relay.tar.gz -C /opt
```

The relay is now in the directory `/opt/dragoneye-relay`. To update the relay, stop it,
delete this directory and extract the new archive. The history is in another directory.

## Secrets

The relay has two secrets:

- The webhook secret, which Alertmanager sends with each alert. Without it,
  anybody who can reach the relay could write to the history.
- The access token, which you enter in the app. Everybody who has it can read the
  whole history and register a device for push messages.

Create a system user and generate both files:

```sh
useradd --system --user-group dragoneye-relay
install -d -m 750 -g dragoneye-relay /etc/dragoneye-relay
umask 027
openssl rand -hex 32 >/etc/dragoneye-relay/webhook-secret
openssl rand -hex 32 >/etc/dragoneye-relay/access-token
chgrp dragoneye-relay /etc/dragoneye-relay/*
```

The relay does not start if a secret has less than 32 characters, if both are the
same, or if each user of the machine can read or write one of the files.

To replace a secret, write a new file and restart the relay. After a new access
token, enter it in each app. After a new webhook secret, also change the copy that
Alertmanager reads.

> **Warning:** Never use a Grafana password or token as the access token. The
> relay does not need a login of Grafana, and the app never sends one to it.

## Configuration

The relay reads environment variables. If a value is missing or wrong, it does
not start, and the message names the variable.

| Variable                                   | Default     | Content                                                   |
| ------------------------------------------ | ----------- | --------------------------------------------------------- |
| `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE`      | required    | File with the webhook secret                              |
| `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`        | required    | File with the access token                                |
| `DRAGONEYE_RELAY_DATABASE`                 | required    | Path of the SQLite file, which the relay makes            |
| `DRAGONEYE_RELAY_HOST`                     | `127.0.0.1` | Address to listen on                                      |
| `DRAGONEYE_RELAY_PORT`                     | `9095`      | Port to listen on                                         |
| `DRAGONEYE_RELAY_RETENTION_DAYS`           | `30`        | Days until an alert is deleted after its end              |
| `DRAGONEYE_RELAY_ALERTMANAGER_URL`         | not set     | URL of Alertmanager, for example `http://127.0.0.1:9093`  |
| `DRAGONEYE_RELAY_MAX_DEVICES`              | `100`       | Devices that can register for push messages, up to 1000   |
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
Environment=DRAGONEYE_RELAY_ACCESS_TOKEN_FILE=/etc/dragoneye-relay/access-token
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

The unit, the commands for the secrets, the Caddy example and the restore of a backup
on this page are tested on NixOS, with a certificate that Caddy signs itself. As of
December 2026 they have not been tried on another distribution, where the path of the
Java runtime and the options of `useradd` can be different.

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

Do not put forward-auth in front of the relay. The app sends the access token and
cannot use a login page.

### Push messages

The relay sends a push message to each registered device when Alertmanager sends an
alert. The message has the fingerprints of the alerts and no label. If a push server
or Google says that a device is gone, the relay removes the device. If there is no
answer, the relay tries again for about 10 minutes. The alerts that come in the meantime
wait in the same message, and a new alert starts the next try at once.

When you stop the relay, it does not finish the messages that it is sending or that wait
for another try, and they are lost. Alertmanager already has its answer for them, so the
phone only hears of such an alert when Alertmanager repeats it after `repeat_interval` or
when the alert ends.

A device is a profile on a phone. If the relay already has
`DRAGONEYE_RELAY_MAX_DEVICES` devices, it refuses a new one, and the app shows
_Relay refused the phone_. The app registers once a day, and the relay deletes a device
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
            accessTokenFile = "/etc/dragoneye-relay/access-token";
            alertmanagerUrl = "http://127.0.0.1:9093";
          };
        }
      ];
    };
  };
}
```

The module creates the user, starts the service `dragoneye-relay` and keeps the database
in `/var/lib/dragoneye-relay`. It does not create the secrets, the reverse proxy or the
receiver of Alertmanager.

| Option                   | Default                               | Variable                                   |
| ------------------------ | ------------------------------------- | ------------------------------------------ |
| `webhookSecretFile`      | required                              | `DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE`      |
| `accessTokenFile`        | required                              | `DRAGONEYE_RELAY_ACCESS_TOKEN_FILE`        |
| `database`               | `/var/lib/dragoneye-relay/history.db` | `DRAGONEYE_RELAY_DATABASE`                 |
| `host`                   | `127.0.0.1`                           | `DRAGONEYE_RELAY_HOST`                     |
| `port`                   | `9095`                                | `DRAGONEYE_RELAY_PORT`                     |
| `retentionDays`          | `30`                                  | `DRAGONEYE_RELAY_RETENTION_DAYS`           |
| `maxDevices`             | `100`                                 | `DRAGONEYE_RELAY_MAX_DEVICES`              |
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

## Check the installation

The first command shows that the relay runs, the second one reads the alerts of the
last hour with the access token:

```sh
curl https://relay.example.org/api/v1/health
curl --header @<(printf 'Authorization: Bearer %s' "$(</etc/dragoneye-relay/access-token)") \
  --json "$(jq -n '{range: {start: (now - 3600 | todate), end: (now | todate)}}')" \
  https://relay.example.org/api/v1/history/query
```

The status shows whether webhooks arrive. It also needs the access token:

```sh
curl --header @<(printf 'Authorization: Bearer %s' "$(</etc/dragoneye-relay/access-token)") \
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

`devices` is the number of registered devices. A phone counts once for each profile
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
  access token in the app again.
- `Alertmanager does not give its alerts`: the relay cannot reach
  `DRAGONEYE_RELAY_ALERTMANAGER_URL`, or the address needs a login.
- `The task cleanup fails` or `The task comparison fails`: the text after it is the error
  of SQLite, for example because the disk is full.

If the app or `curl` gets the status 503 with `The query takes too long`, the relay did
not find enough entries within 20 seconds. Use a shorter time range. A query can have at
most 50 matchers.

If the phones get no push message, look for these lines:

- `Refused a new device`: the relay has `DRAGONEYE_RELAY_MAX_DEVICES` devices.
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

The history and the devices are in one SQLite database. The backup also contains the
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
