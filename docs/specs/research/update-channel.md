# Research: update channel (follow-up 8)

Marks: **run** = executed here on 2026-12-27, **read** = read in source or documentation, **assumed** = not checked.
Skill invoked: `technical-voice:technical-voice`. No file in the repository was changed. No Gradle and no `nix build` ran.

## A) Reference sources

| Source                          | Version                                                                                                             | Licence                    | Use                                                                                                                                            |
| ------------------------------- | ------------------------------------------------------------------------------------------------------------------- | -------------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------- |
| `fdroid/fdroidserver` (GitLab)  | nixpkgs `2.4.5-unstable-2026-06-11`, commit `00932d0a715b43b3ecf8da44826abf2ba65dd8b4`. PyPI has 2.4.6 (2026-11-25) | AGPL-3.0-or-later          | Tool. `update.py`, `index.py`, `signindex.py`, `common.py` read                                                                                |
| `fdroid/fdroidclient` (GitLab)  | 2.0.3 (2026-10-29)                                                                                                  | GPL-3.0-or-later (assumed) | Read: `libs/database/.../repo/RepoAdder.kt`, `RepoUriGetter.kt`, `libs/index/.../UpdateChecker.kt`, `app/.../install/SessionInstallManager.kt` |
| `ImranR98/Obtainium`            | main, 1.7.6                                                                                                         | GPL-3.0 (assumed)          | Read: `lib/app_sources/github.dart`, `fdroidrepo.dart`, `providers/source_provider.dart`                                                       |
| `github/docs`                   | main                                                                                                                | CC-BY                      | REST limits, conditional requests, User-Agent, Pages limits, reusable workflows                                                                |
| `actions/deploy-pages`          | v5.0.1 = `368f82528645a54fb793d4d04e342629a3f51346`                                                                 | MIT                        | Website                                                                                                                                        |
| `actions/upload-pages-artifact` | v5.0.1 = `184611a949513b20f61dfa428290541c8711cfdf`                                                                 | MIT                        | Website                                                                                                                                        |

Nothing is ported, so `NOTICE.md` needs no new entry.

### fdroidserver

- **run** `nix eval` of the flake's nixpkgs: `fdroidserver` exists, wraps `apksigner` 37.0.0 and `gradlew-fdroid`, and depends on
  about 70 Python packages in its closure. **run** `cache.nixos.org` has its narinfo (status 200), so the release job needs no
  other binary cache.
- **run** That exact commit, installed from source in a Python environment (not the nix package), ran `fdroid update` on
  pre-built APKs in `unshare -rn` (no network), without Gradle, with a HOME that cannot be written. It took about 3 seconds.
- **run** Output: `entry.jar`, `entry.json`, `index-v2.json`, `index-v1.jar/.json`, `index.jar/.xml`, `index.html`, `index.css`,
  `index.png` (QR code), `icons/`, `status/`. `index.html` links `https://fdroid.link/#<address>?fingerprint=<SHA-256>`.
- **run** `entry.json` has the timestamp and the SHA-256 of `index-v2.json`. Only `entry.jar` is signed (JAR signature v1).
  `apksigner verify --print-certs --min-sdk-version 23 --max-sdk-version 24 entry.jar` prints the certificate. It fails for a
  changed `entry.json`.
- **run** `config.yml` accepts `keystorepass: {env: NAME}` and `keypass: {env: NAME}`. After a run no file had the password.
  A wrong password ends with status 1. A missing variable ends with a Python traceback, so the script must check it first.
- **run** Two APKs with the same application ID and `versionCode` but other content are accepted with status 0. Both are in the
  index. Only two APKs with equal bytes are an error. "One ID, one repository" thus fails silently and not loudly.
- **run** With `AllowedAPKSigningKeys` set to another key, `fdroid update` prints warnings, ends with status 0 and publishes an
  index with 0 packages. The script must check the content of the index. Quote the fingerprint in YAML: a value of digits
  only is read as a number and refused.
- **read** Without `metadata/<id>.yml`, `index.py` leaves the package out of the index with a log line only.
- **run** The `added` date of an old version survives a new run when the old `index-v2.json` is in `repo/`, also without `tmp/`.
- **run** An APK with an adaptive vector icon only gets no icon. `metadata/<id>/en-US/images/icon.png` gives one.
  `images/phoneScreenshots/` works too. A `changelogs/<versionCode>.txt` did not appear as `whatsNew`, so the draft uses the
  field `Changelog` (a URL), which works.
- **run** `CurrentVersionCode` is not necessary. Index v1 gets the highest one, and index v2 has no such field.
- **run** `aapt2 dump packagename` prints the application ID of an APK.
- **run** The old formats are signed with SHA-1 by `jarsigner`, which worked with the JDK of this machine. Whether the JDK of
  `nix/java.nix` still permits it is **assumed**. Clients on Android 16 use `entry.jar`.

### F-Droid client 2.0.3

- **read** `RepoAdder.kt` looks for an existing repository by its certificate. A second address with the same key becomes
  `IsNewMirror` and is added as a user mirror of the first one. Two repositories with one key are thus not possible.
- **read** `UpdateChecker` compares `versionCode` only and expects one series per application ID.
- **read** `RepoUriGetter` accepts a path that ends in `/repo`, `fdroid.link` and lower or upper case fingerprints.
- **read** `SessionInstallManager` uses `USER_ACTION_NOT_REQUIRED`, `PACKAGE_SOURCE_STORE` and requests update ownership.

### Application ID in the repository

- `relay/.../GoogleServicesFile.kt` finds the Firebase client by `org.dr460nf1r3.dragoneye`, so `full` must keep the ID.
- `core/auth/.../oidc/LoginRedirect.kt` and `AndroidManifest.xml` have the scheme as a constant. It does not follow the ID.
- `surface/src/main/res/xml/surface_shortcuts.xml` has `targetPackage` two times as a constant.
- `scripts/e2e.sh` (`app=`) and `BaselineProfileGenerator.kt` (`APP`) have it as a constant.
- `docs/specs/wear-os.md` wants the watch application to have the ID of the phone app in `full`.

### GitHub

- **read** 60 requests per hour and IP address without a token. A 304 is free only with an `Authorization` header.
- **read** A request without a `User-Agent` is refused. The latest release excludes drafts and prereleases.
- **read** Pages: at most 1 GB, 10 minutes for a deployment, soft limit of 100 GB traffic per month.
- **read** An event that `GITHUB_TOKEN` causes starts no workflow. A reusable workflow gets at most the permissions of its caller.
- The real answer of the API could not be recorded, because this session has no access to `api.github.com` for other
  repositories. The first work package must record one for the tests.

### Others

- **read** F-Droid documentation: the anti-feature `Tracking` covers "Checking for updates without your knowledge or permission",
  but not when it is opt-in. This decided the default "off, with a question".
- **read** Obtainium reads the `assets` of the GitHub release and filters by a regular expression (`apkFilterRegEx`). No check of
  `SHA256SUMS` was found in `github.dart` or `source_provider.dart`. It can also read an F-Droid repository by application ID.
- **read** Android developer verification (developer.android.com): since 2026-09-30 in Brazil, Indonesia, Singapore and Thailand
  for installations from a list of app stores. Worldwide for all apps planned for 2027. It registers a package name with its
  key. `adb` and an "advanced flow" remain for others.

## B) Implementation with what exists

Reused unchanged:

- `scripts/make-test-key.sh`, `apk-checksums.sh`, `test-lib.sh` with `installable_release` (it makes real small APKs).
- `Configuration.Provider` in `DragonEyeApplication`, the pattern of `RegistrationWorker` and `SurfaceWorker`.
- `NoticeCard`, `SwitchRow`, `SectionHeading` of `core:ui`, `Browser` of `app/shell`. MockWebServer is in the catalog.

Reused with a change:

- `sign-release.sh` (checks the ID, gives checksums), `publish-release.sh` (fifth file), `check-release.sh` (second fingerprint),
  `check-pipeline.sh`. The last one has a fixed list of steps, one step with secrets, one environment, and "docs.yml only
  manually", so most of its rules for the release job change.
- `test-lib.sh`: its APKs have other package names and no `versionCode`, which the new tests need.
- `docs.yml` (today a manual build with an artifact), `ci.yml` (job `Website`, three new steps), `nix/release-shell.nix`,
  `nix/checks.nix` (`scripts` gets `fdroidserver`, `docs` builds the site with a sample).
- `app/build.gradle.kts` (suffix), `SettingsScreen`, `SettingsState`, `SettingsViewModel`, `DeviceFiles`, `StoreModule`.
  `SettingsViewModel` combines four flows and has five parameters, so the section gets an own view model.
- `NotificationChannels.replaceProfiles` deletes only channel groups, so a channel without a group is safe.
  `PushStart` starts the schedules, and the new schedule starts next to it.

New: `scripts/build-fdroid-repo.sh`, `scripts/fetch-fdroid-repo.sh`, `fdroid/`, the modules `core:update`, `data:github` and
`update`, the pages "Install and update" and the key steps in `releases.md`.

Graph lines: see section 8 of the draft. `ModuleBorderTest` permits OkHttp in each `:data:` module, so no rule changes.

Work packages:

1. Application ID of `foss`: `app/`, `surface_shortcuts.xml`, `e2e.sh`, baseline profile, `sign-release.sh`. First, and before
   the first release. It touches `app/build.gradle.kts` and the surface module.
2. Repository build: `scripts/build-fdroid-repo.sh`, `fetch-fdroid-repo.sh`, `fdroid/`, tests, `nix/`. After 1.
3. Pipeline and website: `.github/`, `check-pipeline.sh`, `publish-release.sh`, `check-release.sh`, their tests. After 2.
4. `core:update`, `data:github`, `testing:fakes`, `core:device`. In parallel to 1, 2 and 3.
5. `update` and the section in `feature:settings`, wiring in `app`. After 4.
6. Documentation and images. After 3 and 5.

Test stack: no change to `nix/stack.nix` or `dev/stack`. GitHub is replaced by MockWebServer, and `fdroidserver` needs no server.

## C) Risks

- Developer verification can make each installation from this repository hard for a user in 2027, for both application IDs.
- A tool with about 70 Python packages runs next to the repository key and in the job with the write permissions. The APK key is
  gone at that time, and the checksums of the APKs are compared again. A hostile process of the same user could still
  change the scripts in the workspace. A second job with a second approval would remove this.
- The nix package of `fdroidserver` itself has not run here, only its source with the package versions of PyPI.
- The size of a release APK is unknown. The debug APKs have 60 and 62 MB. Six files of that size are 366 MB, which is below
  500 MB but above a third of the Pages limit.
- `targetPackage="@string/..."` in the XML of a static shortcut is **assumed** to work.
- "Latest" of GitHub follows the date of the commit, so a release from an old commit is not the latest one.
- A move of the GitHub repository changes the Pages address. F-Droid users then add the new address, with the same key.
- Only a device can prove: the F-Droid client with link and QR code, the update without a dialog, the chooser for the redirect
  with both apps installed, Obtainium, the notification on the lock screen.
- Only a real tag can prove: the approval, the deployment to Pages from a tag, the attestation of five files.
