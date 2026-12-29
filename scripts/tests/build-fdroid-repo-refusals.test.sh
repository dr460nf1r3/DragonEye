#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/tests/fdroid-lib.sh
source "$scripts/tests/fdroid-lib.sh"

use_test_key apk
fdroid_project
use_fdroid_key fdroid
mkdir "$work/none"
passes "build-fdroid-repo: has a repository for the refusals" release_of 1.2.0 "$work/none"
passes "build-fdroid-repo: has a repository with two versions for the refusals" release_of 1.3.0 "$work/signed-1.2.0"

# Each refusal below starts from a complete release 1.4.0 and the archive of 1.3.0.
previous=$work/signed-1.3.0
refused() {
	refuses "build-fdroid-repo: $1" "$2" release_of 1.4.0 "${3:-$previous}"
	[ ! -e "$(archive_of 1.4.0)" ] || failed "build-fdroid-repo: $1" "there is an archive to publish"
	is_clean || failed "build-fdroid-repo: $1" "the keystore is still there"
}
DRAGONEYE_FDROID_KEYSTORE='' refused "names a missing keystore" "DRAGONEYE_FDROID_KEYSTORE is empty"
DRAGONEYE_FDROID_KEYSTORE_PASSWORD='' refused "names a missing password" "DRAGONEYE_FDROID_KEYSTORE_PASSWORD is empty"
DRAGONEYE_FDROID_KEYSTORE_PASSWORD=wrong refused "refuses a wrong password" "did not build the repository"
DRAGONEYE_FDROID_MAX_BYTES=1000 refused "refuses an archive that is too large" "larger than 1000 bytes"
refused "refuses a directory that the download did not make" "does not exist" "$work/missing"
sed --in-place 's/^## \[1.4.0\]/## [1.5.0]/' CHANGELOG.md
refused "refuses a version without a changelog" "has no section for 1.4.0"
sed --in-place 's/^## \[1.5.0\]/## [1.4.0]/' CHANGELOG.md
# fdroid update ends with success and an index without a package when it refuses each APK.
mkdir "$work/bin"
cat >"$work/bin/fdroid" <<SH
#!/bin/sh
sed --in-place 's/^AllowedAPKSigningKeys: .*/AllowedAPKSigningKeys: "$(<"$work/fdroid.sha256")"/' metadata/*.yml
exec "$(command -v fdroid)" "\$@"
SH
chmod +x "$work/bin/fdroid"
PATH=$work/bin:$PATH refused "refuses an index without a package" "does not have exactly the expected versions"

# changed_archive <command...> runs the command in the unpacked repository of 1.3.0 and packs it again.
changed_archive() {
	unpacked 1.3.0
	(cd "$work/repo" && "$@")
	mkdir -p "$work/changed"
	tar --create --gzip --file "$work/changed/dragoneye-fdroid.tar.gz" --directory "$work" repo
}
changed_archive sed --in-place 's/1.2.0/1.2.9/' index-v2.json
refused "refuses a changed old index" "is not the one that entry.json names" "$work/changed"
changed_archive sed --in-place 's/"version"/"versioN"/' entry.json
refused "refuses a changed old entry" "the signed entry.json" "$work/changed"
changed_archive cp dragoneye-1.2.0-foss.apk dragoneye-1.2.0-full.apk
refused "refuses a changed old APK" "dragoneye-1.2.0-full.apk is not the file in the index" "$work/changed"
changed_archive cp dragoneye-1.2.0-foss.apk other.apk
refused "refuses an old APK that the index does not have" "not in the index" "$work/changed"

refuses "build-fdroid-repo: refuses a version that is not higher than each old one" "10200 is not higher than 10300" \
	release_of 1.2.0 "$previous"

cp "$work/only-apks-1.4.0/dragoneye-1.4.0-foss.apk" "$work/foss.apk"
cp "$work/only-apks-1.4.0/dragoneye-1.4.0-full.apk" "$work/only-apks-1.4.0/dragoneye-1.4.0-foss.apk"
refused "refuses the APK of the other flavor" "the application ID of foss is org.dr460nf1r3.dragoneye, not"
cp "$work/foss.apk" "$work/only-apks-1.4.0/dragoneye-1.4.0-foss.apk"

use_test_key other
refused "refuses an old APK with another key" "the certificate of dragoneye-1.2.0-full.apk"
use_test_key apk
use_fdroid_key other-fdroid
refused "refuses an old repository with another key" "the certificate of entry.jar"
cp "$work/fdroid.sha256" .github/fdroid-certificate.sha256
refused "refuses a key that is not the one of the pinned certificate" "the certificate of entry.jar" "$work/none"
