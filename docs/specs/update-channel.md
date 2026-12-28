# Update channel

Follow-up 8. Users get each release through an own F-Droid repository, and the app can tell that a new version exists.

## 1. Decisions

- Repository: The release pipeline publishes a signed F-Droid repository with both flavors on GitHub Pages.
- Check in the app: Once a day the app asks GitHub for the latest release and shows a notice.
- Installation: The app never installs a package. It has no installer and no permission for one.
- Consent: The app makes no request to GitHub before the user turns the check on. The settings ask one time.
- Application IDs: `full` keeps `org.dr460nf1r3.dragoneye`. `foss` gets `org.dr460nf1r3.dragoneye.foss`.
- Order: The new ID of `foss` comes before the first release. After a release it would cost each user the profiles.
- Keys: The repository has its own signing key. It is not the key of the APKs.
- Tool: `fdroidserver` from nixpkgs writes and signs the index. The project has no index code of its own.
- History: The repository has the last three versions of each flavor.
- Website: One Pages site has the book and the repository. Each release publishes both.
- Genuine release: The app opens a fixed page. Android checks the signature of the APK.
- Changelog: The app shows the changes of a new version in the notice, and the changes of the installed version
  after an update. `CHANGELOG.md` is the one source for the app, the GitHub release and the F-Droid repository.
  `scripts/changelog-section.sh` is the only code that reads a section of it.
- Content of the changelog: Only `feat`, `fix` and `perf`, with the features first and without merges, because users
  read it in the app and F-Droid shows only its start. A release without such a commit has one fixed line.

## 2. Reference sources

- `fdroidserver` 2.4.5, commit `00932d0a` of nixpkgs (AGPL-3.0-or-later): A tool of the release. No code is ported.
- F-Droid client 2.0.3 (GPL-3.0-or-later): To read, for its rules about repositories and updates.
- Obtainium 1.7.6 (GPL-3.0): To read, for its choice of a file. It is not a dependency.
- GitHub REST API, `GET /repos/{owner}/{repo}/releases/latest`: The check in the app.
- `actions/upload-pages-artifact` 5.0.1 and `actions/deploy-pages` 5.0.1 (MIT): The website.

## 3. One application ID for each flavor

Both flavors have the same application ID and the same `versionCode` before this follow-up. `fdroid update` accepts two
such APKs without an error, and the client then cannot know which one is the update. A user of `foss` could thus get
the code of Google.

- `foss` gets `applicationIdSuffix = ".foss"`. `full` keeps its ID, because the relay looks for this ID in the
  Firebase file and because the watch application of follow-up 2 needs it.
- The launcher name of `foss` is "DragonEye FOSS", so a user can tell the two apps apart.
- The redirect URI of the login stays `org.dr460nf1r3.dragoneye:/oauth2redirect` for both flavors. An OIDC provider thus
  needs one entry only.
- With both apps on one phone, a browser without Auth Tab lets the user choose the app for the redirect. The wrong app
  refuses it, because it has no login with that state. The user then starts the login again.
- The static shortcuts have the application ID in their intents. Android resolves the intent of a static shortcut with
  the resources of the system (`com.android.server.pm.ShortcutParser` of Android 17), so a string resource of the app
  does not work. The Gradle task `StaticShortcuts` writes the ID into `app/src/main/app_shortcuts.xml` for each flavor.
- The Gradle check `checkFlavorsSideBySide` reads the merged release manifests of both flavors. It compares the
  application IDs and refuses a provider, a permission or a scheme that both have. The scheme of the login is the only
  exception. Android 16 keeps processes, task affinities, notification channels, widgets and jobs apart by
  application.
- `scripts/e2e.sh` and the recording of the baseline profile get the ID of the flavor that they start.
- `scripts/sign-release.sh` compares the ID of each APK with its flavor, with `aapt2 dump packagename`.

Effect on an installed app:

- There is no release yet, so no user of a release is affected.
- `full` from a GitHub release and `full` from the repository have the same key. F-Droid updates the installed app.
- A development build of `foss` keeps the old ID. It does not get updates, and its profiles stay in it.
- A change from one flavor to the other is a new installation without the profiles. The documentation page says this.

## 4. Repository

### Content

- The address is `https://dr460nf1r3.github.io/dragoneye/fdroid/repo`. It ends in `/fdroid/repo`, as clients expect.
- `fdroid/` has the configuration, one metadata file with the shared fields, and the icon. The script writes the
  metadata of each application ID from it.
- `full` has the anti-features `NonFreeDep` and `NonFreeNet`, because it contains the FCM library. `foss` has none.
- The icon is a PNG file, because `fdroidserver` cannot draw the vector icon of the APK. It is a link to a reference
  image of a new screenshot test of the launcher icon. The screenshots are links to the images of the documentation.
- Each version has its section of `CHANGELOG.md` as the "what is new" text of F-Droid
  (`changelogs/<versionCode>.txt`). The script cuts it at 500 characters at the end of a line and adds the link to the
  full text. The metadata also links to the GitHub releases as the changelog.
- `fdroidserver` writes the formats v2, v1 and v0 of the index. All are published, because this needs no work.
- The repository has no archive section. The script removes the oldest version, and the GitHub releases keep each one.

### Build

The script `scripts/build-fdroid-repo.sh` runs in the job `Sign`, after `scripts/sign-release.sh`:

1. It takes the APKs of the last two versions from the repository of the release before.
2. It checks the signature, the application ID and the version of each APK, old and new.
3. It adds the two new APKs and writes the configuration with the fingerprint of the APK key.
4. It runs `fdroid update`.
5. It checks the result: `entry.jar` has the pinned certificate, `entry.json` has the checksum of `index-v2.json`, and
   the index has exactly the expected application IDs, versions and file checksums.
6. It writes `dragoneye-fdroid.tar.gz` with the directory `repo`, and adds its checksum to `SHA256SUMS`.

Step 5 is necessary. `fdroid update` ends with success and an empty index when it refuses each APK.

- An earlier step without a secret downloads the repository of the release before, from
  `releases/latest/download/dragoneye-fdroid.tar.gz` and without a token. Status 404 means that there is none. The
  build then starts empty and prints a notice. Each other error stops the release.
- The script uses the old index only when its signature is correct. The index then keeps the date of each old version.
- `scripts/check-fdroid-repo.sh` checks a repository. The build uses it for the old and for the new one, and the website
  uses it again before the deployment.
- `fdroidserver` starts with an empty environment, so its libraries do not see the tokens of the job.
- `repo/status` of `fdroidserver` has paths of the machine. The script leaves it out.
- The build needs no network and no Gradle. `fdroidserver` reads the finished APKs.
- `versionCode` stays the calculation of section 7.6 of the base specification. It is equal for both flavors.
  The new `versionCode` must be higher than each one in the repository, or the script fails.
- The script fails when the archive is larger than 500 MB. The limit of a Pages site is 1 GB.

### Key

- The key is an RSA key with 4096 bits in its own PKCS12 keystore, with the alias `dragoneye-fdroid`.
- The secrets `DRAGONEYE_FDROID_KEYSTORE` and `DRAGONEYE_FDROID_KEYSTORE_PASSWORD` are in the GitHub environment
  `release`. Only the step that builds the repository reads them, and it does not get the key of the APKs.
- The step writes the keystore to a temporary directory outside of the repository and deletes it at its end. The
  configuration of `fdroidserver` has the name of the environment variable, not the password.
- `.github/fdroid-certificate.sha256` has the fingerprint. The job `Release tag` refuses a tag without this file.
- The owner creates the key and keeps a copy of the keystore and the password
  outside of GitHub, and separate from the copy of the APK key. The place is not recorded in the repository.
- A lost repository key costs each user one action: they add the repository again with a new fingerprint. The apps
  and the profiles stay. A lost APK key is worse, because each user then has to install the app again.
- Whoever has the repository key only cannot give a user a changed APK, because Android refuses its signature. Such a
  person can hide an update.

## 5. Pipeline and website

- `docs.yml` becomes the workflow of the website. It builds the book, puts the directory `repo` of the latest release
  below `fdroid/`, and deploys the result. Before the first release it deploys the book alone.
- The job `Website` of `ci.yml` calls `docs.yml` for a tag, after the job `Release`. The owner can also start
  `docs.yml` by hand, for a correction of the book.
- A GitHub release that a workflow creates starts no other workflow. The call is thus explicit.
- The website is made only from a commit and from the latest release. No branch has APKs, and no job without the
  environment `release` can write a valid index.
- The deploy job is the only one with `pages: write`. It uses the environment `github-pages`, which must permit the
  tags `*.*.*`. The build job has only `contents: read`.
- One deployment runs at a time, and a newer one waits.
- The website always takes the latest release and not the one of its tag. A second run of an old job thus cannot bring
  back an old repository.
- The release has a fifth file, `dragoneye-fdroid.tar.gz`. The attestation covers it, and `scripts/publish-release.sh`
  expects it. The names of the other files do not change.
- `scripts/sign-release.sh` gives the checksums of the signed files as a step output. `scripts/publish-release.sh`
  compares them again, so the repository build cannot change an APK without a failure.
- `scripts/check-pipeline.sh` gets the new steps, the second step with secrets, the permissions and the environment of
  the website. The table of jobs in `docs/src/development.md` gets the job `Website`.
- The shells `release` and `ci` and the check `scripts` get what they need of `fdroidserver`, `jq` and `yq`.
  `fdroidserver` comes from `cache.nixos.org`, so the job `Sign` trusts no new binary cache.

A failure of the website does not remove the release. The owner starts the failed job again.

## 6. Installation page

The documentation gets the page "Install and update" for users:

- F-Droid: The page has the link of the repository with its fingerprint. It also links to the page that `fdroidserver`
  writes into the repository, which has the QR code.
- The flake check `docs` compares the fingerprint on the page with `.github/fdroid-certificate.sha256`. Until this file
  exists, the page has no link and says so, because a link without a fingerprint is a risk and one to a missing repository
  does not work. `scripts/check-install-page.sh` then prints the link that the page needs. The same address in a browser
  shows the page of `fdroidserver` with the QR code.
- Obtainium: The page has the URL of the GitHub repository and the filter `-full\.apk$` or `-foss\.apk$`. Obtainium can
  also read the F-Droid repository, with the application ID of the flavor. The names `dragoneye-<version>-<flavor>.apk`
  are thus fixed, and a test compares them with the filters.
- APK file: The page has the steps to check the checksum, the attestation and the certificate.
- The page says what each flavor contains, and that each source uses the same APK key.

## 7. Check in the app

### Request

- The app sends `GET https://api.github.com/repos/dr460nf1r3/dragoneye/releases/latest`. GitHub leaves out drafts and
  prereleases there.
- The request has no token, no cookie and no query. It has the headers `Accept`, `X-GitHub-Api-Version` and
  `User-Agent: DragonEye`. The API version is `2026-03-10`, because GitHub ends `2022-11-28` on 10 March 2028 and then
  answers with status 410. The endpoint of a release is the same in both. The request does not contain the installed version, the flavor, the phone or a profile.
- GitHub sees the IP address and the time. The settings and the documentation page say this, before the check is on.
- The client is a new `OkHttpClient` without the credentials, the trust settings and the connections of a profile. It
  trusts only the certificates of the system.
- The app uses no `ETag`. Without a token, GitHub counts an answer 304 against the limit too, and a stored `ETag` could
  identify a phone.
- GitHub permits 60 requests per hour for one IP address. With status 403 or 429 the app waits until the next day. A
  shared address can reach this limit through other users.
- The app reads at most 1 MB of the answer, and it follows no redirect.
- "Check now" always sends a request, also on the day of a status 403 or 429, because the user asks for it.

### Result

- The app reads `tag_name` and `body`. The tag must have the form `MAJOR.MINOR.PATCH` with the limits of `versionCode`. Each
  other value counts as a failed check.
- A notice exists when this version is higher than the installed one. It ends when the user installed the update.
- The app builds the address of the release page from a constant and the checked version. It uses no URL of the answer.
  The page thus opens without the confirmation for an address from a server (section 4.3 of the specification).
- `body` is the changelog of the release, which the release job writes from the section of `CHANGELOG.md`. The app
  treats it as untrusted text. It keeps at most 4000 characters, shows headings and list items of Markdown, and shows
  each other mark as plain text. A link in the text is not a link in the app.
- There is no signed metadata file. A wrong answer can only show a wrong number or a wrong text, or hide an update. It
  cannot lead to another page, and Android refuses an APK with another key. The card names GitHub as the source of the text.

### Schedule

- WorkManager runs the check each day while the setting is on, with the constraint of a network. It uses the
  one `WorkManager` of the application and adds no initializer.
- The unique work `update-check` has the policy `UPDATE`, so a start of the app does not begin the period again.
- Turning the check on starts the first check at once. Turning it off cancels the work and deletes the stored result.
- A failed check does not repeat on the same day and gives no notification.
- The schedule follows the stored switch. The screens thus only write the setting, and no contract starts or stops work.

### User interface

- The app asks the question in the onboarding: the app can ask GitHub once a day for a new version, and GitHub sees
  the IP address. The actions are "Turn on" and "Not now". The check is off until the user selects "Turn on".
- The onboarding is a short flow before the first profile: a welcome page, this question, and the profile form. It has
  one page per step, a progress mark, and "Back". Each later question of this kind gets a page there. The app shows it at
  each start until a profile exists, and the user can leave it with "Back". After the first profile, "Back" leads to the
  settings and not into the onboarding.
- A link from a notification, a widget, the tile or a shortcut opens nothing until a profile exists. The onboarding stays
  open with the text that the user typed.
- The texts of the app are English and German. The text of a changelog stays in the language of the release.
- "Turn on" and "Not now" look the same, because the app works in the same way with each answer.
- A user who has a profile from an earlier version gets the question as a card on the start screen, until the
  user answers it. A user who left the onboarding before the question gets the same card.
- The settings get the section "Updates".
- After the answer, the section has a switch, the installed version, the time of the last successful check, and
  "Check now". A failed manual check shows the reason.
- A new version shows a `NoticeCard` in this section, with the version, the name of the file for this flavor and the
  actions "What is new" and "Open release page". The card says that an F-Droid client offers the update by itself.
- If a watch has the app, this card and the one after an update also name the file for the watch. See section 10 of
  [wear-os.md](wear-os.md).
- "What is new" opens a sheet with the changelog of the new version. When versions are between the installed and the
  new one, the sheet has the note that the release page has the changes of each version.
- The section also has the entry "Changes in this version". It shows the section of `CHANGELOG.md` for the installed
  version, which the build puts into the APK. It needs no network and exists also while the check is off.
- After an update, the app shows a `NoticeCard` "Updated to <version>" one time on the start screen, with the action
  "What is new". The card stays until the user closes it or the sheet. The app shows no
  dialog for this.
- The start screen shows one card of the app at a time, first the update and then the question. The card is above the
  list of the dashboards. A start screen without a list shows its own message, and the card waits.
- The app also posts one notification per version, on its own channel "App updates" with low importance and no sound.
  A manual check counts too. Without the notification permission, the version counts as announced, so a permission that
  comes later shows no old news. The channel exists only while the check is on. A tap opens the release page in the browser.
- The app does not ask for the notification permission for this. Without the permission, only the card appears.
- The notification has no data of a stack, so it is visible on the lock screen. It works the same with the app lock on.

## 8. Modules

- `core:update` (JVM): `ReleaseVersion`, the contracts `ReleaseSource`, `UpdateSettings` and `UpdateDisplay`, the
  decision when a notice appears.
- `data:github` (JVM): `ReleaseSource` with OkHttp, the address of the release page.
- `update` (Android): The worker, the schedule, the notification and its channel.

Existing modules:

- `core:device` stores the settings in a file of its own. They are not encrypted, because they hold no secret.
- `feature:settings` gets the onboarding, the section, the sheet and both cards, because they share one view model. The
  dashboard list has a slot for a card, and `app` connects the two.
- `app` gives the installed version and the flavor from its `BuildConfig`, and the changelog from its resources.
- `core:ui` gets the eye of the notifications, which the welcome page shows too, and the picture of the lock screen.
- `testing:fakes` gets a fake for each contract. `UpdateSettings` has a contract test.

New lines and edges of the graph in section 4.3 of the base specification:

```
app                ──▶ core:update, data:github, update
feature:settings   ──▶ core:surface, core:update
core:device        ──▶ core:update
update             ──▶ core:update, core:ui
data:github        ──▶ core:update
core:update        ──▶ core:model
```

`data:github` gives a `CheckFailure` and not a `StackError`, because GitHub is no service of the stack and the texts for
a `StackError` tell the user to look at the profile. `data:github` does not depend on `core:auth`, so no credential can reach this request. An architecture test checks that
only `data:github` contains the host `api.github.com`. Both flavors have the same code, without a library of Google.

## 9. Not in this follow-up

- A download or an installation of an update in the app.
- An entry in `f-droid.org`. It needs a recipe that builds `foss` without Nix, and a comparison with the signed APK of
  this project. The pipeline already proves that two builds are equal, but only with the same tools and SDK of Nix.
- The watch application in the repository. The F-Droid client on a phone cannot install to a watch, and the file has the
  same application ID and version code as `full`.
- A beta channel, translations of the metadata, a mirror of the repository.

The design must not prevent them. A build for `f-droid.org` can leave out the module `update`.

## 10. Tests

- Changelog: a script test proves that the release text, the F-Droid text and the text in the APK come from the same
  section, and that a version without a section fails the release. A unit test gives the app a `body` with a link, HTML,
  a very long line and 1 MB of text, and checks what the sheet shows. Screen images of the sheet and of both cards.
  Scripts, in `scripts/tests/` and the flake check `scripts`, which has no network:

- A repository with two throwaway keys and real small APKs: the first release, a second release that keeps the first,
  a fourth release that removes the first, and the dates of the old versions.
- Refusals: an APK with another key, a wrong application ID, a wrong repository key, a missing secret, a lower
  `versionCode`, a changed old index, an index without a package, an archive that is too large.
- No keystore and no password is in the output, the archive or the temporary directory.
- The download step: status 404 starts empty, and each other error stops the release.
- `scripts/check-pipeline.sh` refuses a workflow where another step reads the new secrets, where another job deploys the
  website, or where the website does not wait for the release.
- `scripts/build-site.sh` puts a test repository next to a book, and refuses a symbolic link and a wrong signature. The
  flake check `scripts` has this test, because it already has the tools of the repository.

App:

- MockWebServer: a new version, the same version, a lower version, status 403, 404 and 429, broken JSON, a
  tag that is not a version, an answer that is too large, a timeout. One test compares all headers of the request.
- Unit tests: the comparison of versions, the notice, one notification per version, the state after an update.
- Robolectric: no request and no work before the consent, one work after two starts, no work after the
  switch is off, the channel, a tap that opens the fixed address, a phone without the notification permission.
- `ProcessStartTest` proves that WorkManager still starts only one time.
- Screen images: the question, the switch, the notice, a failed check, light and dark.
- The Gradle check `checkFlavorsSideBySide` refuses `REQUEST_INSTALL_PACKAGES` in a merged manifest. A small end-to-end step installs both flavors at the same time.

The test stack needs no change. The app calls no server of the stack for this feature.

On a device with a real F-Droid client:

- Add the repository through the link and through the QR code, and see both apps with the correct fingerprint.
- Install version 1 of each flavor and update it to version 2. The profiles stay.
- Update an app that came from a GitHub release.
- Add both flavors, log in with a browser that has Auth Tab and with one that has not.
- Update the app through Obtainium with each filter.

## 11. Security

- The app has no permission to install packages, and it opens only the release page of this project.
- The request to GitHub is the only request of the app to a third party that the user does not configure. It is off
  until the user turns it on. It does not start with a login or with a profile.
- The two signing keys are separate. An error in `fdroidserver` or in one of its many Python libraries happens after the
  key of the APKs is deleted. Both steps are in one job, so this is not a complete border.
- The F-Droid client checks the fingerprint, the signature of the index and the checksum of each APK. A changed Pages
  site thus gives an error and no other app.
- The link of the repository always contains the fingerprint. Without it, the client trusts the first key that it sees.
- The address of the repository contains no secret, and the project gets no statistics of its users. GitHub sees each
  download.

## 12. Done

The rules "Done means" of `AGENTS.md` apply. Also:

- One release has passed through the pipeline, and its website has the book and the repository.
- The five tests on a device in section 10 have passed, with two real releases.
- The page "Install and update" exists, and `introduction.md`, `README.md` and `development.md` agree
  with it.
- Section 3 of the base specification names the F-Droid repository in the row "Distribution".

## 13. Open

- Only the owner can create the repository key, add its secrets and keep its copy.
- The owner must set the source of GitHub Pages to "GitHub Actions" and permit the tags in `github-pages`. On the free
  plan, Pages needs a public repository.
- The size of a release APK is not measured. The limit of 500 MB for six APKs and the traffic limit of GitHub (100 GB
  per month) depend on it.
- Android developer verification: Since 30 September 2026, certified phones in Brazil, Indonesia, Singapore and Thailand
  verify installations from a list of app stores. Google plans the check for all apps worldwide in 2027. The owner
  decides whether to register. A registration needs both application IDs. Without one, a user needs the advanced flow
  of Android or `adb`.

## Decisions that the owner can change

1. `foss` gets its own application ID. Alternative: two repositories with the same ID. They need two repository
   keys, because the F-Droid client takes a second address with a known key as a mirror of the first one. A user with
   both could change the flavor by accident.
2. `full` keeps the old ID. Alternative: `foss` keeps it, which needs a change of the relay and of each
   Firebase project.
3. The check is off until the user answers the question. Alternative: on by default. F-Droid marks an app that checks
   for updates without permission with the anti-feature `Tracking`.
4. Both flavors ask the same question. Alternative: no check in `foss`.
5. The redirect URI is the same for both flavors. Alternative: one for each, which each OIDC provider has to permit.
6. The repository keeps three versions of each flavor. More versions need more space on Pages.
7. The website shows the book of the release. Alternative: the book of `main`, which can describe unreleased features.
8. The app shows the changelog of GitHub as plain text and needs no signed metadata file. Alternative: a file with a signature, for which the
   app needs a third key or a check of the F-Droid index.
9. The notification has low importance and exists one time per version.
10. The repository is built in the job `Sign`, with one approval. Alternative: a separate job, which keeps the two keys
    on different machines and needs a second approval for each release.
