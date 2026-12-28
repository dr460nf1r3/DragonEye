#!/usr/bin/env bash
# Adds an F-Droid repository with this release and the two before to the files of a release:
# build-fdroid-repo.sh <version> <directory of sign-release.sh> <directory of fetch-fdroid-repo.sh>
# DRAGONEYE_FDROID_KEYSTORE is a PKCS12 keystore in base64, whose key has the alias dragoneye-fdroid and the password of
# the keystore. DRAGONEYE_FDROID_KEYSTORE_PASSWORD is this password.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 3 ] ||
	fail "usage: build-fdroid-repo.sh <version> <directory of sign-release.sh> <directory of fetch-fdroid-repo.sh>"
version=$1 signed=$2 before=$3
limit=${DRAGONEYE_FDROID_MAX_BYTES:-500000000}
scripts=$(cd "$(dirname "$0")" && pwd)

[ -n "${DRAGONEYE_FDROID_KEYSTORE:-}" ] || fail "DRAGONEYE_FDROID_KEYSTORE is empty"
[ -n "${DRAGONEYE_FDROID_KEYSTORE_PASSWORD:-}" ] || fail "DRAGONEYE_FDROID_KEYSTORE_PASSWORD is empty"
[ -d "$before" ] || fail "$before does not exist. fetch-fdroid-repo.sh makes it"
use_build_tools

work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT
base64 --decode <<<"$DRAGONEYE_FDROID_KEYSTORE" >"$work/fdroid.p12" || fail "DRAGONEYE_FDROID_KEYSTORE is not base64"
unset DRAGONEYE_FDROID_KEYSTORE
build=$work/build
repo=$build/repo
mkdir -p "$repo/icons" "$build/metadata" "$work/home"

# badging <APK> <attribute> prints an attribute of the first line of aapt2.
badging() { aapt2 dump badging "$1" | sed -nE "1 s/.* $2='([^']*)'.*/\1/p"; }

code=$(badging "$signed/dragoneye-$version-full.apk" versionCode)
if [ -e "$before/$(fdroid_archive)" ]; then
	tar --extract --gzip --no-same-owner --file "$before/$(fdroid_archive)" --directory "$work" repo
	"$scripts/check-fdroid-repo.sh" "$work/repo"
	newest=$(jq '[.packages[].versions[].manifest.versionCode] | max' "$work/repo/index-v2.json")
	((code > newest)) || fail "the versionCode $code is not higher than $newest, which users have already"
	jq --raw-output '([.packages[].versions[].manifest.versionCode] | unique | .[-2:]) as $kept
		| .packages[].versions[] | select(.manifest.versionCode | IN($kept[])) | .file.name | ltrimstr("/")' \
		"$work/repo/index-v2.json" >"$work/kept"
	while read -r name; do cp "$work/repo/$name" "$repo"; done <"$work/kept"
	# fdroidserver takes the date of each older version from it.
	cp "$work/repo/index-v2.json" "$repo"
fi
cp "$signed/dragoneye-$version-full.apk" "$signed/dragoneye-$version-foss.apk" "$repo"
cp --dereference fdroid/en-US/icon.png "$repo/icons/icon.png"

for flavor in full foss; do
	id=$(application_id "$flavor")
	mkdir "$build/metadata/$id"
	cp --recursive --dereference fdroid/en-US "$build/metadata/$id"
	mkdir "$build/metadata/$id/en-US/changelogs"
	{
		cat fdroid/both.yml "fdroid/$flavor.yml"
		echo "AllowedAPKSigningKeys: \"$(expected_certificate "$(apk_certificate)")\""
		printf 'CurrentVersion: "%s"\nCurrentVersionCode: %s\nBuilds:\n' "$version" "$code"
	} >"$build/metadata/$id.yml"
	for apk in "$repo"/dragoneye-*-"$flavor.apk"; do
		check_signature "$apk" "$(apk_certificate)"
		check_application_id "$apk" "$flavor"
		apk_version=$(badging "$apk" versionName) apk_code=$(badging "$apk" versionCode)
		[ "${apk##*/}" = "dragoneye-$apk_version-$flavor.apk" ] || fail "the version of ${apk##*/} is $apk_version"
		# fdroidserver only reads the changelog of a version that has a build.
		printf '  - versionName: "%s"\n    versionCode: %s\n' "$apk_version" "$apk_code" >>"$build/metadata/$id.yml"
		"$scripts/fdroid-changelog.sh" CHANGELOG.md "$apk_version" >"$build/metadata/$id/en-US/changelogs/$apk_code.txt"
		echo "$id $apk_version $apk_code $(sha256sum "$apk" | cut -d ' ' -f 1)" >>"$work/expected"
	done
done

{
	cat fdroid/config.yml
	printf '%s: %s\n' keystore "$work/fdroid.p12" sdk_path "$ANDROID_HOME" \
		jarsigner "$(command -v jarsigner)" keytool "$(command -v keytool)"
} >"$build/config.yml"
chmod 600 "$build/config.yml"
# With an empty environment, the libraries of fdroidserver do not see the tokens of the job.
(cd "$build" && env --ignore-environment PATH="$PATH" HOME="$work/home" TMPDIR="$work" LC_ALL=C.UTF-8 \
	DRAGONEYE_FDROID_KEYSTORE_PASSWORD="$DRAGONEYE_FDROID_KEYSTORE_PASSWORD" fdroid update) ||
	fail "fdroidserver did not build the repository"
# This is a report with the paths of this machine.
rm -r "${repo:?}/status"

# fdroidserver also ends with success when it refuses each APK.
jq --raw-output '.packages | to_entries[] | .key as $id | .value.versions[]
	| "\($id) \(.manifest.versionName) \(.manifest.versionCode) \(.file.sha256)"' "$repo/index-v2.json" >"$work/actual"
diff <(LC_ALL=C sort "$work/expected") <(LC_ALL=C sort "$work/actual") >&2 ||
	fail "the index does not have exactly the expected versions"
"$scripts/check-fdroid-repo.sh" "$repo"

tar --create --gzip --sort=name --owner=0 --group=0 --numeric-owner --file "$work/$(fdroid_archive)" --directory "$build" repo
size=$(stat --format %s "$work/$(fdroid_archive)")
((size <= limit)) || fail "$(fdroid_archive) is larger than $limit bytes, and GitHub Pages has a limit"
checksum=$(cd "$work" && sha256sum "$(fdroid_archive)")
echo "$checksum" >>"$signed/SHA256SUMS"
mv "$work/$(fdroid_archive)" "$signed"
[ -z "${GITHUB_OUTPUT:-}" ] || echo "file=$checksum" >>"$GITHUB_OUTPUT"
echo "The F-Droid repository has $(wc -l <"$work/expected") APKs"
