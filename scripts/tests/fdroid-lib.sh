# shellcheck shell=bash
# Shared by the tests of the F-Droid repository. Each one sources test-lib.sh first.

work=${work:?} scripts=${scripts:?}

# Another directory for temporary files shows what a script leaves behind.
export TMPDIR=$work/tmp
mkdir "$TMPDIR"

# use_fdroid_key <name> makes a key for the repository and gives it to build-fdroid-repo.sh.
use_fdroid_key() {
	DRAGONEYE_FDROID_KEYSTORE_PASSWORD=fdroid-password
	"$scripts/make-test-key.sh" "$work/$1.p12" "$DRAGONEYE_FDROID_KEYSTORE_PASSWORD" dragoneye-fdroid \
		>"$work/$1.sha256" 2>/dev/null
	DRAGONEYE_FDROID_KEYSTORE=$(base64 --wrap=0 "$work/$1.p12")
	DRAGONEYE_FDROID_CERTIFICATE=$work/$1.sha256
	export DRAGONEYE_FDROID_KEYSTORE DRAGONEYE_FDROID_KEYSTORE_PASSWORD DRAGONEYE_FDROID_CERTIFICATE
}

# fdroid_project makes a repository with what the build of the F-Droid repository reads, and enters it.
fdroid_project() {
	new_repository 1.0.0
	# The files are links to images of the modules, which a copy in the store of Nix also has.
	cp --recursive --dereference "$scripts/../fdroid" .
	chmod -R u+w fdroid
	{
		local version
		for version in 1.4.0 1.3.0 1.2.0 1.1.0 1.0.0; do printf '## [%s] - 2026-12-27\n\n- New in %s\n\n' "$version" "$version"; done
	} >CHANGELOG.md
}

# release_of <version> <directory with the archive of the release before> makes $work/signed-<version> with the archive.
release_of() {
	if [ ! -d "$work/only-apks-$1" ]; then
		sed --in-place "s/versionName = .*/versionName = \"$1\"/" app/build.gradle.kts
		signed_release "$1"
		mv "$work/signed-$1" "$work/only-apks-$1"
	fi
	rm -rf -- "${work:?}/signed-$1"
	cp --recursive "$work/only-apks-$1" "$work/signed-$1"
	"$scripts/build-fdroid-repo.sh" "$1" "$work/signed-$1" "$2"
}

archive_of() { echo "$work/signed-$1/dragoneye-fdroid.tar.gz"; }
# unpacked <version> makes $work/repo with the repository of the release.
unpacked() {
	rm -rf -- "${work:?}/repo"
	tar --extract --file "$(archive_of "$1")" --directory "$work"
}
is_clean() { [ -z "$(ls -A "$TMPDIR")" ]; }
