#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The commands write down how they were called. DEVICE is the state of the phone, and DEBUGGABLE its property.
mkdir -p "$work/bin" "$work/repository/scripts" "$work/state/caddy/pki/authorities/local"
cp "$scripts/baseline-profile.sh" "$scripts/adb-lib.sh" "$work/repository/scripts"
cat >"$work/bin/adb" <<'SH2'
#!/bin/sh
case $* in
get-state) [ -n "$DEVICE" ] && echo "$DEVICE" ;;
"shell getprop ro.debuggable") printf '%s\r\n' "$DEBUGGABLE" ;;
"shell id -u") grep --quiet --line-regexp "adb root" "$CALLS" 2>/dev/null && echo 0 || echo 2000 ;;
*) echo "adb $*" >>"$CALLS" ;;
esac
SH2
cat >"$work/bin/gradle" <<'SH2'
#!/bin/sh
echo "gradle in $PWD: $*" >>"$CALLS"
exit "$GRADLE_STATUS"
SH2
cat >"$work/bin/openssl" <<'SH2'
#!/bin/sh
# Android names a CA by the old hash of its subject.
case $* in *-subject_hash_old*) echo 0a1b2c3d ;; *) echo ffffffff ;; esac
SH2
chmod +x "$work"/bin/*
export PATH=$work/bin:$PATH CALLS=$work/calls DEVICE='' DEBUGGABLE=1 GRADLE_STATUS=0
export DRAGONEYE_STATE=$work/state DRAGONEYE_DOMAIN=example.org
ca=$DRAGONEYE_STATE/caddy/pki/authorities/local/root.crt

record() { "$work/repository/scripts/baseline-profile.sh"; }
without_stack() { env --unset=DRAGONEYE_STATE "$work/repository/scripts/baseline-profile.sh"; }
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$CALLS"; }

refuses "baseline-profile: names the command that starts the stack" "run it with with-stack" without_stack
refuses "baseline-profile: refuses a stack without a CA" "the test stack has no CA in $ca" record
echo certificate >"$ca"
refuses "baseline-profile: names the way to start the missing device" "nix run .#emulator" record
DEVICE=offline refuses "baseline-profile: refuses a device that does not answer" "exactly one connected device" record
export DEVICE=device
DEBUGGABLE=0 refuses "baseline-profile: refuses a device of a user" "does not permit adb root" record
passes "baseline-profile: changes no device and builds nothing after a refusal" test ! -e "$CALLS"

prints "baseline-profile: records the profile and names the next step" \
	"Commit app/src/main/generated/baselineProfiles" record
passes "baseline-profile: installs the CA under the name that Android looks for" \
	called "adb push $ca /data/misc/user/0/cacerts-added/0a1b2c3d.0"
passes "baseline-profile: forwards the port of the stack" called "adb reverse tcp:8443 tcp:8443"
passes "baseline-profile: gives the address of Grafana to the recording" called \
	"gradle in $work/repository: :app:generateBaselineProfile -Pandroid.testInstrumentationRunnerArguments.grafanaUrl=https://grafana.example.org:8443"

GRADLE_STATUS=1
if record >"$work/output" 2>&1; then failed "baseline-profile: fails with Gradle" "it passed"; fi
passes "baseline-profile: asks for no commit after a failed recording" test -z "$(grep Commit "$work/output")"
