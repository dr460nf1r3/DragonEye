#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

build_tools=("$ANDROID_HOME"/build-tools/*)

password=test-password
export DRAGONEYE_KEYSTORE_PASSWORD=$password DRAGONEYE_KEYSTORE DRAGONEYE_SIGNING_CERTIFICATE=$work/fingerprint
# Another directory for temporary files shows what the script leaves behind.
export TMPDIR=$work/tmp
mkdir "$TMPDIR"
new_repository 1.2.3
export GITHUB_OUTPUT=$work/step-output

use_key() { DRAGONEYE_KEYSTORE=$(base64 --wrap=0 "$work/$1.p12"); }
for key in right wrong; do
	"$scripts/make-test-key.sh" "$work/$key.p12" "$password" >"$work/$key.sha256"
done
cp "$work/right.sha256" "$work/fingerprint"

installable_release "$work/unsigned" 1.2.3
apks=$work/unsigned/app/build/outputs/apk
APK_CHECKSUMS=$("$scripts/apk-checksums.sh" "$work/unsigned")
export APK_CHECKSUMS
sign_version() {
	rm -rf -- "${work:?}/signed"
	"$scripts/sign-release.sh" "$1" "$work/unsigned" "$work/signed"
}
sign() { sign_version 1.2.3; }
is_clean() { [ -z "$(ls -A "$TMPDIR")" ]; }
has_checksums() (cd "$work/signed" && sha256sum --check --strict SHA256SUMS && [ "$(wc -l <SHA256SUMS)" = 3 ])

use_key right
passes "sign-release: signs both flavors" sign
if grep --quiet --fixed-strings "$password" "$work/output"; then failed "sign-release: does not print the password" "found"; fi
echo "ok    sign-release: does not print the password"
passes "sign-release: the full APK has a valid signature" \
	"${build_tools[0]}/apksigner" verify "$work/signed/dragoneye-1.2.3-full.apk"
passes "sign-release: gives the checksums to the last step of the job" \
	diff <(printf 'files<<END\n%s\nEND\n' "$(<"$work/signed/SHA256SUMS")") "$work/step-output"
passes "sign-release: writes the checksums of both APKs and the relay" has_checksums
passes "sign-release: has the relay with the version" grep --quiet --line-regexp relay "$work/signed/dragoneye-relay-1.2.3.tar.gz"
passes "sign-release: deletes the keystore" is_clean

use_key wrong
refuses "sign-release: refuses another key" "is not the certificate in" sign
passes "sign-release: a wrong key leaves no APK to publish" test ! -e "$work/signed"
passes "sign-release: deletes the keystore after a failure" is_clean

use_key right
DRAGONEYE_KEYSTORE_PASSWORD=another-password refuses "sign-release: refuses a wrong password" "sign-release:" sign
refuses "sign-release: refuses a version that is not the version of the app" "versionName is 1.2.3" sign_version 1.2.4
APK_CHECKSUMS='' refuses "sign-release: needs the checksums of the build" "are not the files" sign
APK_CHECKSUMS=${APK_CHECKSUMS//a/b} refuses "sign-release: refuses an APK of another build" "are not the files" sign
passes "sign-release: leaves no APK of another build to publish" test ! -e "$work/signed"

cp "$apks/full/release/app-full-release-unsigned.apk" "$apks/foss/release/app-foss-release-unsigned.apk"
APK_CHECKSUMS=$("$scripts/apk-checksums.sh" "$work/unsigned")
refuses "sign-release: refuses the APK of the other flavor" \
	"the application ID of foss is org.dr460nf1r3.dragoneye, not org.dr460nf1r3.dragoneye.foss" sign
passes "sign-release: leaves no APK of the other flavor to publish" test ! -e "$work/signed"

DRAGONEYE_KEYSTORE='' refuses "sign-release: names a missing secret" "DRAGONEYE_KEYSTORE is empty" sign
rm "$apks/foss/release/app-foss-release-unsigned.apk"
refuses "sign-release: refuses a missing flavor" "app-foss-release-unsigned.apk" sign
