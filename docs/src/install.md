# Install and update

The app needs Android 16 or later. As of December 2026 there is no release, so you must build
the app yourself, as described in [Development environment and test stack](development.md). This
page describes how you get the app and its updates once there is one.

## Choose a flavor

Each release has two APKs for the phone. They have the same features, except for the way a push
message reaches the phone and the connection to a watch:

| Flavor | Push services                         | Watch | Application ID                  |
| ------ | ------------------------------------- | ----- | ------------------------------- |
| `full` | Firebase Cloud Messaging, UnifiedPush | Yes   | `org.dr460nf1r3.dragoneye`      |
| `foss` | UnifiedPush, no library of Google     | No    | `org.dr460nf1r3.dragoneye.foss` |

If the phone has no Google Play services, use `foss`. Without a relay, there is no difference
for you, because the app then asks Alertmanager by itself. See
[Background updates](background-updates.md).

Android sees the flavors as two apps, so both can be on one phone. They do not share the profiles.
To change the flavor, install the other one and add your profiles there again.

The third APK, `dragoneye-<version>-wear.apk`, is for a watch with Wear OS. Do not install it on the
phone. See [Watch](watch.md#install-and-update).

## Choose a source

All sources have the same APKs, signed with the same key. You can thus install the app from one
source and update it from another one, as long as you stay with one flavor.

### F-Droid repository

The project has a repository of its own for F-Droid clients. It is not a part of `f-droid.org`.
The client updates the app like each other one, and the repository keeps the last three versions.

To make use of it, add the following URL:

- `https://dr460nf1r3.github.io/dragoneye/fdroid/repo?fingerprint=A1CBD497C6673F5A1712A0E86BAB82B771C740E0E21DCA4366DA893A8027663E`

### Obtainium

Obtainium reads the releases on GitHub. Add the address
`https://github.com/dr460nf1r3/dragoneye` and set the filter for APKs by regular expression to the
one of your flavor:

- `-full\.apk$` for `full`
- `-foss\.apk$` for `foss`

Without a filter, Obtainium asks which of the files it should install. The one with `-wear` is not for the phone.

### APK file

Download `dragoneye-<version>-full.apk` or `dragoneye-<version>-foss.apk` from the release page and
open it on the phone. Android asks for the permission to install apps from the browser. To check
the checksum, the origin and the certificate of the file first, see
[Check a downloaded file](#check-a-downloaded-file).

If Android says that the package conflicts with an existing one, the installed app has another
key. This is the case if you built it yourself. You then have to uninstall it first, which deletes
the profiles.

## Let the app look for updates

The app can ask GitHub once a day for a new version. It asks you before it does this: on a new
phone before you add the first profile, and otherwise with a card above the dashboards. Until you
select _Turn on_, the app sends no request to GitHub.

![The question if the app should look for updates, with the buttons Turn on and Not now](images/install/question.png)

GitHub sees your IP address and the time. The request does not contain the version of the app, the
flavor, or anything about the phone and your profiles.

To change your answer, use the switch _Look for updates_ in the section _Updates_ of the settings.
_Check now_ asks GitHub at once. If the check fails, the reason is below it. GitHub permits 60
requests per hour for one address, and all devices behind it count, so in a large network the check
can fail for a reason that is not on your phone.

If there is a new version, the section shows it with the name of the file for your flavor. If your
watch has the [watch app](watch.md#install-and-update), it also shows the name of the file for the watch.

![A new version in the settings, with the name of its file and the buttons Open release page and What is new](images/install/notice.png)

The app also shows one notification for each new version. It has the channel _App updates_ and
makes no sound. If the app has no permission for notifications, only the settings show the version.

The app never downloads or installs a version. _Open release page_ opens the page on GitHub in the
browser. An F-Droid client or Obtainium finds the version by itself.

## See what changed

_What is new_ shows the changes of the new version before you install it. The text is from the
release page. If you skipped a version, the page of that version has its changes.

![The changes of a new version, in the groups Features and Bug fixes](images/install/changes.png)

After an update, the app shows a card above the dashboards until you close it.

![The card after an update, with the buttons What is new and Close](images/install/updated.png)

_Changes in this version_ in the settings shows the changes of the installed version at any time.
This text is in the app, so it needs no network and no consent. A build that is not from a release
has no text there.

## Check a downloaded file

`SHA256SUMS` only shows that the download is complete. The attestation shows that
the workflow of the repository built the file from the tag. The relay has no signature,
so the attestation is the only proof of its origin. To check both, run the
following in the directory with the files:

```sh
sha256sum --check --ignore-missing SHA256SUMS
gh attestation verify dragoneye-<version>-full.apk --repo dr460nf1r3/dragoneye
gh attestation verify dragoneye-<version>-wear.apk --repo dr460nf1r3/dragoneye
gh attestation verify dragoneye-relay-<version>.tar.gz --repo dr460nf1r3/dragoneye
```

You can also check the certificate of an APK. `apksigner` is in the build tools of the Android
SDK, and the fingerprint must be the one in `.github/signing-certificate.sha256`:

```sh
apksigner verify --print-certs dragoneye-<version>-full.apk
```
