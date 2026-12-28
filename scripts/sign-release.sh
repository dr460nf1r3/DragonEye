#!/usr/bin/env bash
# Signs the APKs of both flavors and of the watch app, and adds the relay archive:
# sign-release.sh <version> <directory with the files of apk-checksums.sh> <new directory>
# DRAGONEYE_KEYSTORE is a PKCS12 keystore in base64, whose key has the alias dragoneye and the password of the
# keystore. DRAGONEYE_KEYSTORE_PASSWORD is this password. APK_CHECKSUMS is the output of apk-checksums.sh in the build job.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 3 ] || fail "usage: sign-release.sh <version> <directory with the files of apk-checksums.sh> <new directory>"
version=$1 unsigned=$2 signed=$3

[ -n "${DRAGONEYE_KEYSTORE:-}" ] || fail "DRAGONEYE_KEYSTORE is empty"
[ -n "${DRAGONEYE_KEYSTORE_PASSWORD:-}" ] || fail "DRAGONEYE_KEYSTORE_PASSWORD is empty"
[ ! -e "$signed" ] || fail "$signed exists already"
app=$(app_version)
[ "$version" = "$app" ] || fail "the release is $version, but versionName is $app"
"$(dirname "$0")/apk-checksums.sh" "$unsigned" "${APK_CHECKSUMS:-}"
use_build_tools

work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT
base64 --decode <<<"$DRAGONEYE_KEYSTORE" >"$work/release.p12" || fail "DRAGONEYE_KEYSTORE is not base64"
unset DRAGONEYE_KEYSTORE

mkdir "$work/signed"
for apk in "${apks[@]}"; do
	source=$unsigned/$(unsigned_apk "$apk")
	name=${source##*/}
	target=$work/signed/dragoneye-$version-$apk.apk
	[ -f "$source" ] || fail "$source does not exist"
	zipalign -c -P 16 4 "$source" >/dev/null || fail "$name is not aligned"
	check_application_id "$source" "$apk"
	check_device "$source" "$apk"
	built=$(badging "$source" versionName)
	[ "$built" = "$version" ] || fail "the version of $name is $built, not $version"
	apksigner sign --ks "$work/release.p12" --ks-type PKCS12 --ks-key-alias dragoneye \
		--ks-pass env:DRAGONEYE_KEYSTORE_PASSWORD --v1-signing-enabled false --v4-signing-enabled false \
		--out "$target" "$source" ||
		fail "apksigner did not sign $name"
	check_signature "$target" "$(apk_certificate)"
	echo "Signed $apk"
done
# The archive has no signature of its own. Its checksum is in SHA256SUMS, and the attestation covers both.
cp "$unsigned/$(relay_archive)" "$work/signed/dragoneye-relay-$version.tar.gz"
(cd "$work/signed" && sha256sum -- * >"$work/SHA256SUMS" && mv "$work/SHA256SUMS" .)
# The directory only appears when each APK is correct, so a later step cannot publish a wrong one.
mv "$work/signed" "$signed"
# Later steps can change a file of this directory, but not an output of this step.
[ -z "${GITHUB_OUTPUT:-}" ] || printf 'files<<END\n%s\nEND\n' "$(<"$signed/SHA256SUMS")" >>"$GITHUB_OUTPUT"
