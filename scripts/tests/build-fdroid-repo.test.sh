#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/tests/fdroid-lib.sh
source "$scripts/tests/fdroid-lib.sh"

use_test_key apk
fdroid_project
use_fdroid_key fdroid
mkdir "$work/none"
export GITHUB_OUTPUT=$work/step-output

# versions <filter for each version> prints a line for each version in the index, sorted.
versions() {
	jq --raw-output ".packages | to_entries[] | .key as \$id | .value.versions[] | \"\\(\$id) \\(.manifest.versionName)\" + $1" \
		"$work/repo/index-v2.json" | LC_ALL=C sort
}
has_versions() {
	diff <(for id in org.dr460nf1r3.dragoneye org.dr460nf1r3.dragoneye.foss; do printf "$id %s\n" "$@"; done) <(versions '""')
}
has_no_secret() {
	! grep --recursive --quiet --fixed-strings -e "$DRAGONEYE_FDROID_KEYSTORE_PASSWORD" -e "$HOME" -e "$TMPDIR" "$work/output" "$work/repo" &&
		[ -z "$(find "$work/repo" -name '*.p12' -o -name '*.yml' -o -name status)" ]
}
checksums_are_right() (cd "$work/signed-$1" && sha256sum --check --strict SHA256SUMS && [ "$(wc -l <SHA256SUMS)" = 5 ])
shows() { [ "$(jq --raw-output "$1" "$work/repo/index-v2.json")" = "$2" ]; }
full='.packages["org.dr460nf1r3.dragoneye"]'
foss='.packages["org.dr460nf1r3.dragoneye.foss"]'

passes "build-fdroid-repo: builds the first repository" release_of 1.0.0 "$work/none"
unpacked 1.0.0
passes "build-fdroid-repo: prints and keeps no secret and no path of the machine" has_no_secret
passes "build-fdroid-repo: deletes the keystore" is_clean
passes "build-fdroid-repo: has one version of each flavor" has_versions 1.0.0
passes "build-fdroid-repo: leaves the watch app out, because a phone would get it as an update" \
	test "$(find "$work/repo" -name '*.apk' -printf '%f\n' | LC_ALL=C sort | xargs)" = "dragoneye-1.0.0-foss.apk dragoneye-1.0.0-full.apk"
passes "build-fdroid-repo: adds the checksum of the archive" checksums_are_right 1.0.0
passes "build-fdroid-repo: gives the checksum of the archive to the job that publishes" \
	grep --quiet --line-regexp --fixed-strings \
	"file=$(grep --fixed-strings dragoneye-fdroid.tar.gz "$work/signed-1.0.0/SHA256SUMS")" "$GITHUB_OUTPUT"
passes "build-fdroid-repo: has the certificate that the release expects" "$scripts/check-fdroid-repo.sh" "$work/repo"
passes "build-fdroid-repo: marks the network of Google in full" \
	shows "$full.versions[].antiFeatures | keys | join(\" \")" "NonFreeDep NonFreeNet"
passes "build-fdroid-repo: foss has no anti-feature" shows "$foss.versions[] | has(\"antiFeatures\")" false
passes "build-fdroid-repo: tells the flavors apart" shows "$foss.metadata.name[]" "DragonEye FOSS"
passes "build-fdroid-repo: has an icon" shows "$full.metadata.icon[\"en-US\"].name != null" true
passes "build-fdroid-repo: has the images of the documentation" \
	shows "$full.metadata.screenshots.phone[\"en-US\"] | length > 1" true
passes "build-fdroid-repo: has the changes of the version" shows "$full.versions[].whatsNew[\"en-US\"]" \
	"- New in 1.0.0

https://github.com/dr460nf1r3/dragoneye/releases/tag/1.0.0"
passes "build-fdroid-repo: has a page with the link and the fingerprint" \
	grep --quiet --ignore-case "fdroid.link/#.*/dragoneye/fdroid/repo?fingerprint=$(<"$work/fdroid.sha256")" "$work/repo/index.html"
dates=$(versions '" \(.added)"')

passes "build-fdroid-repo: keeps the version of the release before" release_of 1.1.0 "$work/signed-1.0.0"
unpacked 1.1.0
passes "build-fdroid-repo: has two versions" has_versions 1.0.0 1.1.0
passes "build-fdroid-repo: keeps the date of the old version" diff <(echo "$dates") <(versions '" \(.added)"' | grep " 1.0.0 ")
passes "build-fdroid-repo: does not mark the newest version as a beta" shows "[$full.versions[] | has(\"releaseChannels\")] | any" false

passes "build-fdroid-repo: builds the third repository" release_of 1.2.0 "$work/signed-1.1.0"
passes "build-fdroid-repo: builds the fourth repository" release_of 1.3.0 "$work/signed-1.2.0"
unpacked 1.3.0
passes "build-fdroid-repo: removes the oldest version" has_versions 1.1.0 1.2.0 1.3.0
passes "build-fdroid-repo: has no APK without an entry in the index" test "$(find "$work/repo" -name '*.apk' | wc -l)" = 6
