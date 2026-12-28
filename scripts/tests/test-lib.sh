# shellcheck shell=bash
# Shared by the scripts/tests/*.test.sh files. Each test runs a script and compares its status and its output.
set -euo pipefail

scripts=$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)
export scripts
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT

export GIT_AUTHOR_NAME=Test GIT_AUTHOR_EMAIL=test@example.org
export GIT_COMMITTER_NAME=Test GIT_COMMITTER_EMAIL=test@example.org
export GIT_CONFIG_GLOBAL=/dev/null GIT_CONFIG_SYSTEM=/dev/null

failed() {
	echo "FAIL  $1: $2" >&2
	sed 's/^/      /' "$work/output" >&2
	exit 1
}

# passes <name> <command...>
passes() {
	"${@:2}" >"$work/output" 2>&1 || failed "$1" "the command failed"
	echo "ok    $1"
}

# refuses <name> <text> <command...> needs a failure whose output has the text, so another defect cannot satisfy it.
refuses() {
	if "${@:3}" >"$work/output" 2>&1; then failed "$1" "the command passed"; fi
	grep --quiet --fixed-strings -- "$2" "$work/output" || failed "$1" "the output does not have \"$2\""
	echo "ok    $1"
}

# prints <name> <text> <command...>
prints() {
	passes "$1" "${@:3}" >/dev/null
	grep --quiet --fixed-strings -- "$2" "$work/output" || failed "$1" "the output does not have \"$2\""
	echo "ok    $1"
}

# new_repository <version> makes a repository with an app version on main and enters it.
new_repository() {
	rm -rf -- "${work:?}/repository"
	git init --quiet --initial-branch main "$work/repository"
	cd "$work/repository"
	mkdir app .github
	printf 'android {\n    versionName = "%s"\n}\n' "$1" >app/build.gradle.kts
	git add .
	git commit --quiet -m "feat: add the app"
}

# unsigned_release <directory> makes the files that a release takes from the build, with their paths in the repository.
unsigned_release() {
	local flavor
	for flavor in full foss; do
		mkdir -p "$1/app/build/outputs/apk/$flavor/release"
		echo "$flavor" >"$1/app/build/outputs/apk/$flavor/release/app-$flavor-release-unsigned.apk"
	done
	mkdir -p "$1/wear/app/build/outputs/apk/release" "$1/relay/build/distributions"
	echo wear >"$1/wear/app/build/outputs/apk/release/app-release-unsigned.apk"
	echo relay >"$1/relay/build/distributions/dragoneye-relay.tar.gz"
}

# installable_release <directory> <version> makes the same files with real APKs, because only these can be signed.
installable_release() {
	local flavor watch='<uses-feature android:name="android.hardware.type.watch" />'
	unsigned_release "$1"
	for flavor in full foss; do
		installable_apk "$1/app/build/outputs/apk/$flavor/release/app-$flavor-release-unsigned.apk" "$2" \
			"$([ "$flavor" = full ] || echo ".$flavor")"
	done
	installable_apk "$1/wear/app/build/outputs/apk/release/app-release-unsigned.apk" "$2" "" "$watch"
}

# installable_apk <file> <version> <suffix of the application ID> [<element of the manifest>]
installable_apk() {
	local code platforms=("$ANDROID_HOME"/platforms/android-*) build_tools=("$ANDROID_HOME"/build-tools/*)
	code=$(awk -F . '{ print ($1 * 100 + $2) * 100 + $3 }' <<<"$2")
	cat >"$work/AndroidManifest.xml" <<-XML
		<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="org.dr460nf1r3.dragoneye$3">
			<uses-sdk android:minSdkVersion="36" android:targetSdkVersion="36" />
			${4:-}
			<application android:hasCode="false" />
		</manifest>
	XML
	"${build_tools[0]}/aapt2" link --manifest "$work/AndroidManifest.xml" -I "${platforms[0]}/android.jar" \
		--version-code "$code" --version-name "$2" -o "$work/unaligned.apk"
	"${build_tools[0]}/zipalign" -f -P 16 4 "$work/unaligned.apk" "$1"
}

# test_key <name> <password> [<alias>] makes a keystore and the file with its fingerprint, if they do not exist yet.
test_key() {
	[ -e "$work/$1.p12" ] || "$scripts/make-test-key.sh" "$work/$1.p12" "${@:2}" >"$work/$1.sha256" 2>"$work/output" ||
		failed "$1" "there is no key for the test"
}

# use_test_key <name> gives a keystore for the APKs to sign-release.sh.
use_test_key() {
	DRAGONEYE_KEYSTORE_PASSWORD=test-password
	test_key "$1" "$DRAGONEYE_KEYSTORE_PASSWORD"
	DRAGONEYE_KEYSTORE=$(base64 --wrap=0 "$work/$1.p12")
	DRAGONEYE_SIGNING_CERTIFICATE=$work/$1.sha256
	export DRAGONEYE_KEYSTORE DRAGONEYE_KEYSTORE_PASSWORD DRAGONEYE_SIGNING_CERTIFICATE
}

# signed_release <version> makes $work/signed-<version> as sign-release.sh does, for a repository with this version.
signed_release() {
	local checksums unsigned=$work/unsigned-$1
	installable_release "$unsigned" "$1"
	checksums=$("$scripts/apk-checksums.sh" "$unsigned")
	APK_CHECKSUMS=$checksums "$scripts/sign-release.sh" "$1" "$unsigned" "$work/signed-$1" 2>/dev/null
}

# function_of <file> <name> prints one function, for a script whose other parts cannot run in a test.
function_of() { sed -n "/^$2() {/,/^}/p" "$scripts/$1"; }

# defect <file> <sed expression> <paths...> makes $work/copy with these paths of the repository and one defect.
defect() {
	local path
	rm -rf -- "${work:?}/copy"
	for path in "${@:3}"; do
		mkdir -p "$work/copy/$(dirname "$path")"
		cp -r "$scripts/../$path" "$work/copy/$path"
	done
	chmod -R u+w "$work/copy"
	! declare -F prepare_copy >/dev/null || prepare_copy || return
	sed --in-place "$2" "$work/copy/$1"
	! cmp --silent "$scripts/../$1" "$work/copy/$1" || {
		echo "the defect did not change $1"
		return 1
	}
}
