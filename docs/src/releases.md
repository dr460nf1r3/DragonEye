# Releases and signing

A release consists of a tag and a GitHub release. The GitHub release has one APK for each
flavor, the APK of the [watch app](watch.md#install-and-update), the archive of the [relay](relay.md), the F-Droid repository as an archive, and a file with
the SHA-256 checksums of these files. The workflow `ci.yml` makes the GitHub release from
the tag, and then publishes this book and the F-Droid repository on GitHub Pages. As of
December 2026 there is no release and no key yet.

The APKs are signed with one key. Android installs an update only if it is signed
with the same key as the installed app. If the key is lost, nobody can update the
app, and each user has to uninstall it first, which deletes the profiles. The watch app has the
same key and the same application ID as the flavor `full`, or the two apps do not find each other.

## Create the signing key

Do this once, before the first release.

1. Enter the development shell with `nix develop`.

2. Create the keystore outside the repository:

   ```sh
   mkdir -m 700 ~/dragoneye-key
   keytool -genkeypair -keystore ~/dragoneye-key/release.keystore -storetype PKCS12 \
     -alias dragoneye -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=DragonEye"
   ```

   `keytool` asks for a password. The alias must be `dragoneye`, and the key has the
   same password as the keystore. The name after `CN=` is public, because each APK
   contains it.

3. Write the fingerprint of the certificate to the repository and commit the file:

   ```sh
   keytool -exportcert -keystore ~/dragoneye-key/release.keystore -alias dragoneye \
     | sha256sum | cut -d ' ' -f 1 > .github/signing-certificate.sha256
   ```

   The file has one line with 64 lowercase hexadecimal digits. The fingerprint is not
   a secret. The pipeline refuses a release if this file is missing or if an APK has
   another certificate. If the password was wrong, `keytool` prints an error and the
   file contains the checksum of that error, so check the file:

   ```sh
   keytool -list -keystore ~/dragoneye-key/release.keystore -alias dragoneye
   ```

   This prints the same fingerprint in uppercase and with colons.

4. Copy `release.keystore` and the password to a place outside GitHub. GitHub never
   shows a secret again, so its copy cannot be used as a backup.

## Create the key of the F-Droid repository

The index of the F-Droid repository has a signature of its own, with a second key. If this key
is lost, each user has to add the repository again with the new fingerprint, but the apps and
the profiles stay. Whoever has only this key cannot give a user a changed app, because Android
checks the key of the APK.

1. Create the keystore outside the repository. Choose another password than for the signing key:

   ```sh
   mkdir -m 700 ~/dragoneye-fdroid-key
   keytool -genkeypair -keystore ~/dragoneye-fdroid-key/fdroid.keystore -storetype PKCS12 \
     -alias dragoneye-fdroid -keyalg RSA -keysize 4096 -validity 10950 -dname "CN=DragonEye F-Droid"
   ```

   The alias must be `dragoneye-fdroid`.

2. Write the fingerprint of the certificate to the repository and commit the file:

   ```sh
   keytool -exportcert -keystore ~/dragoneye-fdroid-key/fdroid.keystore -alias dragoneye-fdroid \
     | sha256sum | cut -d ' ' -f 1 > .github/fdroid-certificate.sha256
   ```

   Compare it with the output of `keytool -list` as for the signing key. The job _Release tag_
   refuses a tag if this file is missing.

   Then run `scripts/check-install-page.sh`. It prints the link of the repository with the new
   fingerprint. Put this link into the section _F-Droid repository_ of the page
   [Install and update](install.md), or the flake check `docs` fails.

3. Copy `fdroid.keystore` and the password to a place outside GitHub. Do not use the place of the
   signing key, so that nobody can take both at once.

## Set up the GitHub environment

The workflow reads the key from an environment, which GitHub only gives to a job
after an approval. On the free plan, an environment can only have required
reviewers in a public repository, so make the repository public first. You need to
be an administrator of the repository on GitHub.

1. In the settings of the repository, open _Environments_ and create an environment
   with the name `release`.

2. Enable _Required reviewers_ and add yourself. Do not enable _Prevent self-review_
   if you are the only reviewer, or nobody can approve your release. Disable _Allow
   administrators to bypass configured protection rules_.

3. Under _Deployment branches and tags_, choose _Selected branches and tags_ and add
   a tag rule with the pattern `*.*.*`. A job on a branch or in a pull request then
   has no access to the environment.

4. Add the four secrets to the environment. Do not add them to the repository,
   because each workflow could read them there.

   ```sh
   base64 --wrap=0 ~/dragoneye-key/release.keystore | gh secret set DRAGONEYE_KEYSTORE --env release
   gh secret set DRAGONEYE_KEYSTORE_PASSWORD --env release
   base64 --wrap=0 ~/dragoneye-fdroid-key/fdroid.keystore | gh secret set DRAGONEYE_FDROID_KEYSTORE --env release
   gh secret set DRAGONEYE_FDROID_KEYSTORE_PASSWORD --env release
   ```

   The commands with `PASSWORD` ask for the password.

5. Delete `~/dragoneye-key` and `~/dragoneye-fdroid-key` if the copies are in their final place.

The job _Release tag_ refuses a tag if the environment does not exist or has no
required reviewer. It cannot see the tag rule and the secrets.

## Set up the website

GitHub Pages serves this book and the F-Droid repository. On the free plan, it needs a public
repository.

1. In the settings of the repository, open _Pages_ and set the source to _GitHub Actions_.

2. Open _Environments_ and select `github-pages`, which GitHub creates in the first step. Under
   _Deployment branches and tags_, add a tag rule with the pattern `*.*.*`. By default the
   environment only permits the default branch, and the job _Website_ of a release would fail.

To publish a correction of the book without a release, run `gh workflow run docs.yml`. The
website then has the book of `main` and the F-Droid repository of the latest release.

## Turn on the pipeline

Until `main` has the workflow, no pipeline starts for `main`, and Renovate has no checks that
prove an update.

1. Merge the branch that has the workflow with the final triggers into `main`. The triggers are
   applied from `.github/enable-triggers.patch`.

   Keep the patch in the repository, because `nix flake check` compares the workflow
   with it. See [Triggers](development.md#triggers).

2. Add a branch rule for `main` that requires a pull request and the check
   `Pipeline result`. GitHub only offers the check in the list after it has run once.
   `release` commits to `main` directly, so you need to be able to bypass the rule.

3. Add a tag rule that lets only you create, move and delete tags with the pattern
   `*.*.*`. A tag starts a release, which then waits for your approval.

4. Install the [Renovate app](https://github.com/apps/renovate) for this repository
   only. It reads `renovate.json`.

Renovate merges minor and patch updates of libraries when all checks are green and
the release is at least 7 days old. All other updates wait for your review. In the
group _code that runs in the pipeline_, look at the changes of each action between
the two commits before you merge, because some actions run in the job that has the
signing key or in the job that can write the release.

## Make a release

Run the following on `main` with a clean working tree, in the development shell:

```sh
release --dry-run
release
git push origin main <version>
```

`release --dry-run` prints the next version and its changelog. `release` writes the
version to `app/build.gradle.kts`, updates `CHANGELOG.md`, commits both and creates
the tag. The version is calculated from the commit messages. To choose another
one, give it as an argument, for example `release 1.0.0`. The version must be higher
than the one before, and its minor and patch numbers must be below 100, because
the `versionCode` has two digits for each of them.

`CHANGELOG.md` is the one source of what changed. The GitHub release, the F-Droid
repository and the app all show the section of the version, so users read your commit
messages. The section has the commits of the types `feat`, `fix` and `perf`, without
merges. A release that has none of them gets the line _Updates of the libraries and
internal changes_. If the section is missing, `release` and the job _Release tag_ stop.

The pushed tag starts the workflow. The commit of the tag must be on `main`, or the job _Release tag_
stops the run.

Once all other jobs have passed, the job _Sign_ waits for the approval. Approve
it on the page of the workflow run. The job then does the following:

- It compares the version with `versionName`, and the APKs and the relay with the
  checksums that the job _Release build_ gave for them.
- It signs the APKs that the job _Release build_ made. The emulator tested the ones of the phone,
  and nothing starts the watch app before the release. See [Test on a real watch](watch-test.md). No
  Gradle plugin runs in the job that has the key, and the job uses no cache of
  another job.
- It checks the application ID and the version of each APK, and that only the watch app is for a
  watch.
- It checks each signature with `apksigner` and compares the certificate with
  `.github/signing-certificate.sha256`.
- It takes the F-Droid repository of the release before, adds the new APKs, removes the
  version before the last three, and signs the index with the second key. It fails if the
  index does not have exactly the expected versions, because `fdroid update` also ends
  without an error when it refuses each APK. The watch app is not in this repository, because a
  client would offer it to a phone as an update of `full`.
- It gives the signed files to the next job as the artifact `signed-release`, and their checksums as
  outputs of the job.

The job _Sign_ can read the keys but cannot write to the repository. The job _Release_ can write and
cannot read the keys. It starts after _Sign_, without a second approval, and does the following:

- It compares the files of the artifact with the checksums of the job _Sign_, because each job of the
  run can replace an artifact.
- It creates a build provenance attestation and the GitHub release. The text of the
  release is the section of the version in `CHANGELOG.md`. It fails if the tag on GitHub moved after
  the workflow started.

If one of the two jobs fails, no release is created. A failure of GitHub itself can be solved by
running the failed jobs again. If only _Release_ failed, this does not sign the files again and needs no
approval. If the tag is wrong, delete the tag, correct the problem on `main` and make a release with a new
version.

After the release, the job _Website_ publishes the book and the F-Droid repository. If it
fails, the release stays. Run the failed job again.

## Check a downloaded file

`SHA256SUMS` only shows that the download is complete. The attestation shows that
the workflow of the repository built the file from the tag. The relay has no signature,
so the attestation is the only proof of its origin. To check both, run the
following in the directory with the files, where `<owner>` is the GitHub account
that has the repository:

```sh
sha256sum --check --ignore-missing SHA256SUMS
gh attestation verify dragoneye-<version>-full.apk --repo <owner>/dragoneye
gh attestation verify dragoneye-<version>-wear.apk --repo <owner>/dragoneye
gh attestation verify dragoneye-relay-<version>.tar.gz --repo <owner>/dragoneye
```

You can also check the certificate of an APK. `apksigner` is in the build tools of the Android
SDK, and the fingerprint must be the one in `.github/signing-certificate.sha256`:

```sh
apksigner verify --print-certs dragoneye-<version>-full.apk
```
