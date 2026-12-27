# shellcheck shell=bash
# Shared by the scripts of a release. Each one sources this file and names itself in its messages.

fail() {
	echo "$(basename "$0" .sh): $*" >&2
	exit 1
}

version_file=app/build.gradle.kts
certificate_file=${DRAGONEYE_SIGNING_CERTIFICATE:-.github/signing-certificate.sha256}

# app_version prints the versionName, from which the build also calculates the versionCode.
app_version() {
	local versions
	[ -f "$version_file" ] || fail "$version_file does not exist, so there is no app version to release"
	mapfile -t versions < <(sed -nE 's/^[[:space:]]*versionName = "([^"]*)"$/\1/p' "$version_file")
	[ "${#versions[@]}" = 1 ] ||
		fail "$version_file must have exactly one line of the form versionName = \"MAJOR.MINOR.PATCH\""
	echo "${versions[0]}"
}

# application_id <flavor> prints the ID that Android and F-Droid know the flavor by.
application_id() {
	case $1 in
	full) echo org.dr460nf1r3.dragoneye ;;
	foss) echo org.dr460nf1r3.dragoneye.foss ;;
	*) fail "there is no flavor $1" ;;
	esac
}

# release_page <version> prints the address of the GitHub release, which has the whole changelog.
release_page() { echo "https://github.com/dr460nf1r3/dragoneye/releases/tag/$1"; }

# Where Gradle writes the files of a release.
unsigned_apk() { echo "app/build/outputs/apk/$1/release/app-$1-release-unsigned.apk"; }
relay_archive() { echo relay/build/distributions/dragoneye-relay.tar.gz; }

# expected_certificate prints the fingerprint of the certificate that signs each release.
expected_certificate() {
	local fingerprint
	[ -f "$certificate_file" ] ||
		fail "$certificate_file does not exist. docs/src/releases.md describes how to create the key and this file"
	fingerprint=$(<"$certificate_file")
	[[ $fingerprint =~ ^[0-9a-f]{64}$ ]] ||
		fail "$certificate_file must have one line with 64 lowercase hexadecimal digits"
	echo "$fingerprint"
}
