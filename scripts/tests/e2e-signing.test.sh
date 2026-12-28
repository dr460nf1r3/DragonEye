#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/release-lib.sh
source "$scripts/release-lib.sh"
# e2e.sh starts an emulator, so the test takes only these functions from it.
eval "$(function_of e2e.sh sign_with_test_key)"
eval "$(function_of e2e.sh install_apks)"
eval "$(function_of e2e.sh test_flavor)"

build_tools=("$ANDROID_HOME"/build-tools/*)
new_repository 1.2.3
export unsigned=$work/unsigned evidence=$work/evidence
installable_release "$unsigned" 1.2.3

# A phone that installs an APK only if its signature is valid.
adb() {
	case $1 in
	install)
		"${build_tools[0]}/apksigner" verify --print-certs "${*: -1}" >>"$work/installed"
		"${build_tools[0]}/aapt2" dump packagename "${*: -1}" >>"$work/packages"
		;;
	uninstall) echo "$2" >>"$work/removed" ;;
	esac
}
record() { [ "$(wc -l <"$work/packages")" = 2 ] || touch "$work/early"; }
install_both() { install_apks && test_flavor full && test_flavor foss; }
has_test_key() {
	[ "$(grep --count --fixed-strings "SHA-256 digest: $(<"$work/fingerprint")" "$work/installed")" = 2 ]
}

# A key of the caller must not get into the test.
export DRAGONEYE_KEYSTORE=release-key DRAGONEYE_KEYSTORE_PASSWORD=release-password APK_CHECKSUMS=''
passes "e2e: signs the APKs of the release build with a key of its own" sign_with_test_key
passes "e2e: installs both flavors" install_both
passes "e2e: the installed APKs have the certificate of the test key" has_test_key
passes "e2e: installs both flavors before the test of the first one" test ! -e "$work/early"
passes "e2e: tests and removes the application that it installed" diff "$work/packages" "$work/removed"

# A step fails, and the job only has the output until somebody reads the evidence.
# shellcheck disable=SC2329 # test_flavor calls them.
failed_step() (
	record() { return 1; }
	on_screen() { echo "the screen has: Sign in"; }
	save_evidence() { :; }
	fail() { exit 1; }
	test_flavor foss
)
refuses "e2e: prints the screen of a failed step" "the screen has: Sign in" failed_step
passes "e2e: leaves no key in the repository" test -z "$(git status --porcelain)"
