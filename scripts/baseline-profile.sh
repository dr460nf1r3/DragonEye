#!/usr/bin/env bash
# Records the baseline profile of the app on the connected device or emulator, against the running test stack:
# with-stack scripts/baseline-profile.sh
# The result is app/src/main/generated/baselineProfiles, which is a part of the next release build.
set -euo pipefail
cd "$(dirname "$0")/.."

fail() {
	echo "baseline-profile: $*" >&2
	exit 1
}

ca=${DRAGONEYE_STATE:?run it with with-stack}/caddy/pki/authorities/local/root.crt
[ -f "$ca" ] || fail "the test stack has no CA in $ca"
[ "$(adb get-state 2>/dev/null)" = device ] ||
	fail "there must be exactly one connected device. Start the emulator with nix run .#emulator"

# Only a debug image, for example the one of the emulator, permits root, and the store of the user needs it.
[ "$(adb shell getprop ro.debuggable | tr -d '\r')" = 1 ] || fail "the device does not permit adb root"
adb root >/dev/null
adb wait-for-device
store=/data/misc/user/0/cacerts-added
certificate=$store/$(openssl x509 -subject_hash_old -noout -in "$ca").0
adb shell mkdir -p "$store"
adb push "$ca" "$certificate" >/dev/null
adb shell "chown -R system:system $store; chmod 755 $store; chmod 644 $certificate"
# The host names of the stack are 127.0.0.1, which is the device itself without this.
adb reverse tcp:8443 tcp:8443 >/dev/null

gradle :app:generateBaselineProfile \
	"-Pandroid.testInstrumentationRunnerArguments.grafanaUrl=https://grafana.${DRAGONEYE_DOMAIN:?run it with with-stack}:8443"
echo "Commit app/src/main/generated/baselineProfiles, and set MISSING_UNTIL in BaselineProfileTest.kt to null"
