# shellcheck shell=bash
# Shared by the scripts of a release. Each one sources this file and names itself in its messages.

fail() {
	echo "$(basename "$0" .sh): $*" >&2
	exit 1
}

version_file=app/build.gradle.kts
# The files with the fingerprints of the two keys.
apk_certificate() { echo "${DRAGONEYE_SIGNING_CERTIFICATE:-.github/signing-certificate.sha256}"; }
fdroid_certificate() { echo "${DRAGONEYE_FDROID_CERTIFICATE:-.github/fdroid-certificate.sha256}"; }

# app_version prints the versionName, from which the build also calculates the versionCode.
app_version() {
	local versions
	[ -f "$version_file" ] || fail "$version_file does not exist, so there is no app version to release"
	mapfile -t versions < <(sed -nE 's/^[[:space:]]*versionName = "([^"]*)"$/\1/p' "$version_file")
	[ "${#versions[@]}" = 1 ] ||
		fail "$version_file must have exactly one line of the form versionName = \"MAJOR.MINOR.PATCH\""
	echo "${versions[0]}"
}

# The APKs of a release: the flavors of the phone app, and the watch app.
flavors=(full foss)
# shellcheck disable=SC2034 # The scripts that source this file read it.
apks=("${flavors[@]}" wear)

# application_id <APK of the list above> prints the ID that Android and F-Droid know it by. The Data Layer connects the
# watch app only with a phone app that has the same ID and the same signature.
application_id() {
	case $1 in
	full | wear) echo org.dr460nf1r3.dragoneye ;;
	foss) echo org.dr460nf1r3.dragoneye.foss ;;
	*) fail "there is no APK $1" ;;
	esac
}

# release_page <version> prints the address of the GitHub release, which has the whole changelog.
release_page() { echo "https://github.com/dr460nf1r3/dragoneye/releases/tag/$1"; }

# Where Gradle writes the files of a release.
unsigned_apk() {
	case $1 in
	wear) echo wear/app/build/outputs/apk/release/app-release-unsigned.apk ;;
	*) echo "app/build/outputs/apk/$1/release/app-$1-release-unsigned.apk" ;;
	esac
}
relay_archive() { echo relay/build/distributions/dragoneye-relay.tar.gz; }
# The file of a release that has the F-Droid repository with this release and the ones before.
fdroid_archive() { echo dragoneye-fdroid.tar.gz; }

# expected_certificate <file> prints the fingerprint of the certificate that signs each APK or each F-Droid index.
expected_certificate() {
	local fingerprint
	[ -f "$1" ] || fail "$1 does not exist. It has the SHA-256 fingerprint of the certificate of the key, in one line"
	fingerprint=$(<"$1")
	[[ $fingerprint =~ ^[0-9a-f]{64}$ ]] || fail "$1 must have one line with 64 lowercase hexadecimal digits"
	echo "$fingerprint"
}

# use_build_tools finds the tools for an APK.
use_build_tools() {
	local build_tools=("${ANDROID_HOME:?}"/build-tools/*)
	[ "${#build_tools[@]}" = 1 ] || fail "$ANDROID_HOME must have exactly one version of the build tools"
	PATH=${build_tools[0]}:$PATH
}

# check_signature <file> <file with the fingerprint> [<option of apksigner>...] accepts one certificate only.
check_signature() {
	local certificates actual expected name=${1##*/}
	expected=$(expected_certificate "$2")
	certificates=$(apksigner verify --print-certs "${@:3}" "$1") || fail "the signature of $name is not valid"
	actual=$(sed -nE 's/.*certificate SHA-256 digest: ([0-9a-f]{64})$/\1/p' <<<"$certificates" | sort --unique)
	[ "$actual" = "$expected" ] || fail "the certificate of $name (${actual:-none}) is not the certificate in $2"
}

# badging <APK> <attribute> prints an attribute of the first line of aapt2.
badging() { aapt2 dump badging "$1" | sed -nE "1 s/.* $2='([^']*)'.*/\1/p"; }

# check_device <file> <APK of the list above> finds the watch app in the place of full, which has the same ID.
check_device() {
	local features
	features=$(aapt2 dump badging "$1" | sed -nE "s/^ *uses-feature: name='([^']*)'$/\1/p")
	if grep --quiet --line-regexp --fixed-strings android.hardware.type.watch <<<"$features"; then
		[ "$2" = wear ] || fail "${1##*/} is for a watch"
	else
		[ "$2" != wear ] || fail "${1##*/} is not for a watch"
	fi
}

# check_application_id <file> <APK of the list above>
check_application_id() {
	local id
	id=$(aapt2 dump packagename "$1") || fail "${1##*/} is not an APK"
	[ "$id" = "$(application_id "$2")" ] || fail "the application ID of $2 is $id, not $(application_id "$2")"
}
