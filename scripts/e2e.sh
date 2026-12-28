#!/usr/bin/env bash
# Tests the release APKs of both flavors on an emulator, against the running test stack:
# with-stack scripts/e2e.sh <directory with the files of apk-checksums.sh> <directory for the evidence of a failure>
# Run it in the root of the repository, which has the version of the app. The job signs with a key of its own.
# The APKs are the ones that a release signs, so this also finds what R8 removed by mistake.
set -euo pipefail
scripts=$(cd "$(dirname "$0")" && pwd)
# shellcheck source=scripts/release-lib.sh
source "$scripts/release-lib.sh"

[ $# = 2 ] ||
	fail "usage: with-stack scripts/e2e.sh <directory with the files of apk-checksums.sh> <directory for the evidence>"
unsigned=$1 evidence=$2
ui_timeout=${DRAGONEYE_E2E_TIMEOUT:-60}
# shellcheck source=scripts/e2e-ui-lib.sh
source "$scripts/e2e-ui-lib.sh"
# shellcheck source=scripts/redact-lib.sh
source "$scripts/redact-lib.sh"
grafana_url=https://grafana.${DRAGONEYE_DOMAIN:?run it with with-stack}:8443
ca=${DRAGONEYE_STATE:?run it with with-stack}/caddy/pki/authorities/local/root.crt

if [ "${DRAGONEYE_E2E_ACCELERATION:-on}" = on ]; then
	[ -r /dev/kvm ] && [ -w /dev/kvm ] || fail "the emulator needs KVM, and /dev/kvm is missing or not permitted"
fi
[ -f "$ca" ] || fail "the test stack has no CA in $ca"
mkdir -p "$evidence"

work=$(mktemp -d)
emulator_pid='' logcat_pid=''
cleanup() {
	[ -z "$logcat_pid" ] || kill "$logcat_pid" 2>/dev/null || true
	if [ -n "$emulator_pid" ]; then
		kill "$emulator_pid" 2>/dev/null || true
		wait "$emulator_pid" 2>/dev/null || true
	fi
	rm -rf -- "${work:?}"
}
trap cleanup EXIT

export ANDROID_SERIAL=emulator-5580 ANDROID_AVD_HOME=$work/avd
mkdir "$ANDROID_AVD_HOME"

sign_with_test_key() {
	local password=e2e-test checksums
	version=$(app_version)
	checksums=$("$scripts/apk-checksums.sh" "$unsigned")
	"$scripts/make-test-key.sh" "$work/key.p12" "$password" >"$work/fingerprint" 2>/dev/null
	APK_CHECKSUMS=$checksums DRAGONEYE_KEYSTORE=$(base64 --wrap=0 "$work/key.p12") DRAGONEYE_KEYSTORE_PASSWORD=$password \
		DRAGONEYE_SIGNING_CERTIFICATE=$work/fingerprint "$scripts/sign-release.sh" "$version" "$unsigned" "$work/apks"
}

wait_for_boot() {
	local deadline=$((SECONDS + ${DRAGONEYE_E2E_BOOT_TIMEOUT:-600}))
	until [ "$(adb shell getprop sys.boot_completed 2>/dev/null | tr -d '\r')" = 1 ]; do
		kill -0 "$emulator_pid" 2>/dev/null || fail "the emulator stopped: $(tail -n 5 "$evidence/emulator.log")"
		((SECONDS < deadline)) || fail "Android did not start in time"
		sleep 2
	done
}

start_emulator() {
	local image
	image=$(cd "${ANDROID_HOME:?}" && echo system-images/*/*/*)
	[ -d "$ANDROID_HOME/$image" ] || fail "the Android SDK must have exactly one system image. Use the default shell"
	avdmanager create avd --name e2e --package "${image//\//;}" --device pixel_7 <<<no >/dev/null
	# With 4 GiB, Android 37 stopped the launcher and the keyboard for lack of memory while the test ran, and the
	# launcher has the gesture bar. A runner has 16 GiB, and the test stack needs about 2 GiB of them.
	emulator -avd e2e -port 5580 -no-window -no-audio -no-boot-anim -no-snapshot -no-metrics -gpu swiftshader_indirect \
		-memory 6144 -accel "${DRAGONEYE_E2E_ACCELERATION:-on}" >"$evidence/emulator.log" 2>&1 &
	emulator_pid=$!
	wait_for_boot
}

# The app reads the store of the user only if the profile permits it, so the test also covers this switch.
trust_test_stack() {
	local directory=/data/misc/user/0/cacerts-added name
	name=$(openssl x509 -subject_hash_old -noout -in "$ca").0
	adb root >/dev/null
	adb wait-for-device
	adb shell mkdir -p "$directory"
	adb push "$ca" "$directory/$name" >/dev/null
	adb shell "chown -R system:system $directory && chmod 755 $directory && chmod 644 $directory/$name"
}

# The host names of the stack are 127.0.0.1, which is the phone itself without this.
connect_stack() { adb reverse tcp:8443 tcp:8443 >/dev/null; }

prepare_android() {
	trust_test_stack
	use_english wait_for_boot
	# Nobody touches the screen during the installation, and nothing can be tapped on a dark or locked one.
	adb shell svc power stayon true
	adb shell input keyevent KEYCODE_WAKEUP
	adb shell wm dismiss-keyguard
	connect_stack
	# A snackbar with a button stays for 10 seconds, and a checked tap can need longer. This is the Android setting
	# "Time to take action", which the snackbar follows.
	adb shell settings put secure accessibility_interactive_ui_timeout_ms 60000
	local scale
	for scale in window_animation_scale transition_animation_scale animator_duration_scale; do
		adb shell settings put global "$scale" 0
	done
	# The keyboard would cover the fields.
	adb shell settings put secure show_ime_with_hard_keyboard 0
}

open_app() {
	adb shell am force-stop "$app"
	adb shell am start -W -n "$app/org.dr460nf1r3.dragoneye.MainActivity" >/dev/null && wait_for_input
}

# The tags are in SetupTags.kt. ScriptedSetupTest does these steps without an emulator.
sign_in() {
	open_app &&
		tap_tag welcome_start &&
		tap_tag updates_decline &&
		write_tag profile_name "Stack" &&
		tap_tag profile_password_login &&
		write_tag profile_grafana_url "$grafana_url" &&
		tap_tag profile_user_certificates &&
		tap_tag profile_save &&
		write_tag login_user_name "local" &&
		write_tag login_password "dragon:eye" &&
		tap_tag login_submit &&
		see "Signed in as Local Editor" &&
		# The app stores the data sources after one more request, and the next step ends the app.
		see_part "Alertmanager data source" swipe
}

# The second start shows that the stored profile and login can be read again.
open_dashboard() {
	open_app &&
		tap "Node overview" swipe &&
		see "Uptime" &&
		see_part "%" swipe
}

# The list of suggestions covers the button until it is closed.
run_query() {
	open_app &&
		tap "Query" &&
		write "PromQL query" "up" &&
		tap "Hide suggestions" &&
		tap "Run" &&
		see_part "127.0.0.1:9090" swipe
}

# The step ends the silence again, because the test of the next flavor needs the alert.
# The list groups by the name of the alert, so the name is a heading and a row shows the summary.
acknowledge_alert() {
	open_app &&
		tap "Alerts" &&
		tap "Test alert that always fires" swipe &&
		tap "Acknowledge" swipe &&
		tap "Undo" &&
		see "Undone"
}

# No alert has this label, so the silence hides nothing from another step.
create_silence() {
	open_app &&
		tap "Alerts" && tap "Silences" && tap "New silence" &&
		write "Label" "e2e" &&
		write "Value" "silence" swipe &&
		write "Comment" "e2e" swipe &&
		tap "Silence" swipe &&
		see "Silence saved"
}

# The profile has no relay, so the settings show that the app asks Alertmanager.
allow_notifications() {
	open_app &&
		tap "Settings" &&
		tap "Alerts on this phone" swipe &&
		tap "Allow notifications" &&
		tap "Allow" &&
		see "Checked every 15 minutes"
}

# Android keeps the loopback addresses in airplane mode, so the test also removes the way to the stack. The step ends
# with the network, also after a failure, because the next flavor needs it.
start_offline() {
	local status=0
	adb shell cmd connectivity airplane-mode enable
	adb reverse --remove tcp:8443
	see_offline || status=$?
	connect_stack
	adb shell cmd connectivity airplane-mode disable
	return "$status"
}

see_offline() {
	open_app &&
		tap "Alerts" &&
		see "No network" &&
		find_on_screen '//node[starts-with(@text, "Saved ")]' stay >/dev/null &&
		find_on_screen '//node[@text="AlwaysFiring"]' swipe >/dev/null
}

save_evidence() {
	local service
	adb exec-out screencap -p >"$evidence/$1.png" || true
	for service in $(process-compose --use-uds process list 2>/dev/null); do
		process-compose --use-uds process logs "$service" --tail 500 2>&1 | redact >"$evidence/$service.log" || true
	done
}

# record <flavor> <command> keeps a video of the command. Android stops a recording after three minutes.
record() {
	local status=0
	adb shell screenrecord --bit-rate 2000000 /sdcard/run.mp4 &
	"$2" || status=$?
	adb shell pkill -INT screenrecord || true
	wait $! || true
	adb pull /sdcard/run.mp4 "$evidence/$1-$2.mp4" >/dev/null || true
	return "$status"
}

# A user can have both flavors on one phone, so both are there while the first one is tested.
install_apks() {
	local flavor
	for flavor in full foss; do
		adb install --no-streaming "$work/apks/dragoneye-$version-$flavor.apk" >/dev/null || fail "$flavor was not installed"
	done
}

test_flavor() {
	local flavor=$1 step
	app=$(application_id "$flavor")
	for step in sign_in open_dashboard run_query acknowledge_alert create_silence allow_notifications start_offline; do
		record "$flavor" "$step" || {
			on_screen >&2
			save_evidence "$flavor"
			fail "$flavor: $step failed. The evidence is in $evidence"
		}
		echo "ok    $flavor: $step"
	done
	adb uninstall "$app" >/dev/null
}

sign_with_test_key
start_emulator
prepare_android
adb logcat -v threadtime >"$evidence/logcat.txt" &
logcat_pid=$!
install_apks
for flavor in full foss; do test_flavor "$flavor"; done
echo "Both flavors passed"
