#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
evidence=$work ui_timeout=2
# shellcheck source=scripts/e2e-ui-lib.sh
source "$scripts/e2e-ui-lib.sh"
# shellcheck source=scripts/redact-lib.sh
source "$scripts/redact-lib.sh"
app=org.example.app

# A screen in a window of 400 x 800 pixels that is three swipes long. The last part has the button.
screen() {
	cat >"$work/screen-$1.xml" <<-XML
		<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>
		<hierarchy rotation="0">
			<node text="Sign in" content-desc="" bounds="[0,0][400,800]">$2</node>
		</hierarchy>
	XML
}
screen 0 '<node text="Name" resource-id="profile_name" content-desc="" bounds="[20,100][380,160]" />'
screen 1 '<node text="" content-desc="Settings" bounds="[300,40][400,140]" />'
screen 2 '<node text="Sign in" resource-id="login_submit" content-desc="" bounds="[40,700][360,760]" />'
echo 0 >"$work/position"
echo 'config: mcc310-mnc260-de-rDE-ldltr-sw411dp-v36' >"$work/config"

# A phone that shows the part of the screen at the position, moves it with a swipe and records each command.
adb() {
	local position
	position=$(<"$work/position")
	echo "$*" >>"$work/calls"
	case "$*" in
	"exec-out cat"*) cat "$work/screen-$position.xml" ;;
	"shell input swipe"*)
		if (($5 > $7)); then position=$((position < 2 ? position + 1 : 2)); else position=$((position > 0 ? position - 1 : 0)); fi
		echo "$position" >"$work/position"
		;;
	"shell pidof"*) echo "${process:-1234}" ;;
	"shell am get-config") cat "$work/config" ;;
	"shell start") sed --in-place "s/de-rDE/${new_language:-en-rUS}/" "$work/config" ;;
	esac
}
sleep() { :; }
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$work/calls"; }

prints "e2e: finds a description" "350 90" center "$(labelled Settings)" "$work/screen-1.xml"
refuses "e2e: does not swipe without the order" "not on the screen after 2 seconds" tap Settings
passes "e2e: stays at the start" grep --quiet --line-regexp 0 "$work/position"
passes "e2e: swipes to a tag at the end" tap_tag login_submit
passes "e2e: taps the button and not the title above it" called "shell input tap 200 730"
passes "e2e: swipes inside the window" called "shell input swipe 200 500 200 300 400"
passes "e2e: goes back to a tag above" write_tag profile_name Stack
passes "e2e: taps the field" called "shell input tap 200 130"
passes "e2e: writes the text" called "shell input text 'Stack'"
refuses "e2e: refuses a text that never appears" "not on the screen after 2 seconds" see "Signed in as local"

# log <process> <message> writes what Android writes for a crash of the process.
log() {
	local line
	while IFS= read -r line; do echo "12-28 10:00:00.000  1234  1234 E AndroidRuntime: $line"; done >"$work/logcat.txt" <<-LOG
		FATAL EXCEPTION: main
		Process: $1, PID: 1234
		java.lang.ExceptionInInitializerError
		$(printf '\t')at a.b.c(SourceFile:1)
		Caused by: java.util.regex.PatternSyntaxException: $2
		name}
		$(printf '\t')... 9 more
	LOG
	echo "12-28 10:00:00.000  1234  1234 I ActivityManager: Killing 1234" >>"$work/logcat.txt"
}
looked_once() { [[ $(grep --count "exec-out cat" "$work/calls") = 1 ]]; }

log org.example.app.foss "Syntax error"
refuses "e2e: ignores a crash of the other flavor" "not on the screen after 2 seconds" see "Never"
log org.example.app "Syntax error with eyJhbGciOi.secret"
rm "$work/calls"
refuses "e2e: names the crash of the app" "org.example.app crashed" see "Never"
passes "e2e: does not wait after a crash" looked_once
refuses "e2e: prints the exception" "java.lang.ExceptionInInitializerError" see "Never"
refuses "e2e: prints the cause without a secret" "Caused by: java.util.regex.PatternSyntaxException: Syntax error with <redacted>" see "Never"
refuses "e2e: prints the second line of the cause" "name}" see "Never"
has_no_stack() { ! crash_report | grep "SourceFile\|9 more\|Killing"; }
passes "e2e: leaves the stack out" has_no_stack
: >"$work/logcat.txt"
process=ended refuses "e2e: names an end without an exception" "ended without an exception" see "Never"

restarts() { grep --count --line-regexp "shell start" "$work/calls" || true; }
wait_for_boot() { echo booted >>"$work/calls"; }
new_language=fr-rFR refuses "e2e: refuses a phone that keeps another language" "language to en-US" use_english wait_for_boot
echo 'config: mcc310-mnc260-de-rDE-ldltr-sw411dp-v36' >"$work/config"
passes "e2e: sets the language" use_english wait_for_boot
passes "e2e: waits for Android after the change" called booted
passes "e2e: accepts an English phone" use_english wait_for_boot
prints "e2e: restarts only a phone in another language" 2 restarts
