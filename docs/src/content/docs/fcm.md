---
title: Push messages with FCM
---

The relay can wake the app through Firebase Cloud Messaging (FCM), the push
service of Google. FCM needs Google Play services on the phone and a Firebase
project that belongs to the operator of the relay. Without them, use UnifiedPush.

Only the flavor `full` of the app contains FCM. The flavor `foss` contains no code
of Google.

## What Google sees

FCM does not encrypt a message for the phone, so Google can read it. A message has
these parts:

- The ID of the device, a random value that the app creates for each relay
- The fingerprints of the alerts that started or ended

A fingerprint is a hash of the labels of an alert. The message has no label,
annotation or address, but Google sees the time of each alert and which alerts come
back. The app then reads the alerts from your own server with your login.

The phone also gets an ID from Google, the Firebase installation ID. The relay needs
it to send a message to the phone. The app does not contact Firebase before a
relay with a Firebase project is in use. The export of delivery data to BigQuery
is off.

## Create a Firebase project

1. Sign in to the [Firebase console](https://console.firebase.google.com/) and
   create a project. Google Analytics is not necessary.
2. In the project overview, add an Android app with the package name
   `org.dr460nf1r3.dragoneye`. This is the
   application ID of the flavor `full`. The flavor `foss` has another one and never
   uses FCM. The package name cannot be changed afterwards, so
   delete the Android app and add it again if you make a mistake.
3. Download `google-services.json`. Skip the steps of the console that change the
   code of an app, because DragonEye gets the values from the relay.
4. In the project settings, open "Service accounts" and generate a new private key.
   The browser downloads a second JSON file.

The relay needs both files:

| File                       | Content                                | Secret |
| -------------------------- | -------------------------------------- | ------ |
| `google-services.json`     | The IDs and the API key of the project | no     |
| Key of the service account | The key that can send messages         | yes    |

Everybody who has the key of the service account can send messages to each phone of
the project. Keep it on the relay only, and make sure that other users of the machine
cannot read it. The app never gets this key. If it leaks, delete it in the Google
Cloud console and generate a new one.

The relay gives the values of `google-services.json` to each app that has the
token of a user. The API key in it only identifies the project. If you restrict this key in the
Google Cloud console, keep the Firebase Installations API and the FCM Registration
API on its list, or the phones cannot register.

## Several relays

An installation of the app uses one Firebase project at a time. If two profiles have
relays with different projects, the profile that registers first uses FCM and the
other one needs UnifiedPush. Relays with the same project can all use FCM, but they get
the same installation ID and can thus see that they have the same phone.

If you move a relay to another Firebase project, the app first ends its registration
at the old one. It uses the new project after the next registration, which runs at
the start of the app and once a day. Until then the profile uses UnifiedPush or gets no
push messages.

## If no message arrives

- Make sure that Google Play services are installed, enabled and up to date.
  Otherwise the app does not offer FCM.
- Check that `google-services.json` is complete. The app does not use FCM if the API
  key does not have the format of Google, or if the project ID, the application ID or
  the sender ID is missing.
- If the phone had no network during the registration, the app tries it again at its
  next start and once a day.
- Android can delay messages for an app that the user stopped in the system
  settings. Open the app again.
