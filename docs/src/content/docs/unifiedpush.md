---
title: UnifiedPush
---

[UnifiedPush](https://unifiedpush.org) brings the push messages of the
[relay](relay.md) to the phone without a service of Google. A second app on the
phone, the distributor, keeps the connection to a push server and gives the
messages to DragonEye. The relay sends its messages to this push server.

A message contains the fingerprints of the alerts and no label. It is encrypted for
the phone, so the push server cannot read it. The push server does see when the
relay sends a message, how large it is, and the IP address of the relay.

## Requirements

- A profile with a relay URL
- A distributor on the phone
- A push server that the phone and the relay can reach over HTTPS

## Install a distributor

[ntfy](https://ntfy.sh) is a distributor and also has its own push server. Install
the ntfy app and open it once. You do not need to subscribe to a topic in ntfy,
because DragonEye requests its own. Other distributors are listed on
[unifiedpush.org](https://unifiedpush.org/users/distributors/).

Then choose the distributor in the
[notification settings](notification-settings.md#push-service). DragonEye does not
register before that, also if there is only one distributor on the phone. This is
because each app can say that it is a distributor. It cannot read the messages, but it
can drop them, and it decides to which address the relay sends them. All profiles use
the same distributor, and each profile has its own address on the push server.

Android can stop a distributor in the background in order to save battery, and
messages then arrive late or not at all. If this happens, turn off the battery
optimisation for the distributor in the system settings.

## Use your own ntfy server

By default, the ntfy app uses the public server `ntfy.sh`. To use your own server,
set it as the default server in the settings of the ntfy app before DragonEye
registers. An address that DragonEye already has stays on the old server.

In the `server.yml` of ntfy, `base-url` must be the public address with `https://`:

```yaml
base-url: https://ntfy.example.org
```

DragonEye does not accept an address with `http://`, because the relay only sends
over HTTPS. The relay must also trust the certificate of the server. See
[Push messages](relay.md#push-messages) if it is from your own certificate authority.

The relay sends its messages without a login. If your server has
`auth-default-access: deny-all`, allow everybody to write to the topics of
UnifiedPush, which start with `up`:

```sh
ntfy access '*' 'up*' write-only
```

This does not allow anybody to read these topics. The user of the ntfy app needs
read access to them.

## If no message arrives

- If one notification is missing and the next ones arrive, Android can have ended the
  app at the moment when the message came. The app stores a message before it reads the
  alerts, but it cannot prevent this in the short time before. The notification comes
  when Alertmanager sends the alert group again, at the latest after `repeat_interval`.
- If ntfy has no subscription for DragonEye, the registration failed. Make sure that
  the phone has a connection and that the distributor is logged in to its server, and
  start DragonEye again.
- If the log of the relay says `A push service did not take a message`, the
  relay cannot reach the push server, or the push server refused the message. On your
  own ntfy server, check the access to the topics that start with `up`.
- If you delete the subscription of DragonEye in the distributor, the registration
  ends. You then need to choose the distributor again.
- If you uninstall the distributor, the registrations of all profiles end. DragonEye
  does not use another distributor until you choose it.
