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
field='class="android.widget.EditText" resource-id="profile_name" content-desc="" bounds="[20,100][380,200]"'
screen 0 "<node text=\"\" focused=\"false\" password=\"false\" $field />"
screen 1 '<node text="" content-desc="Settings" bounds="[300,40][400,140]" />'
screen 2 '<node text="Sign in" resource-id="login_submit" content-desc="" bounds="[40,700][360,760]" />'
echo 0 >"$work/position"
echo 'config: mcc310-mnc260-de-rDE-ldltr-sw411dp-v36' >"$work/config"

# arrives <event> fails if the phone loses this event. The file lost-<event> has the number of the next lost ones.
arrives() {
	local lost
	lost=$(cat "$work/lost-$1" 2>/dev/null || echo 0)
	((lost == 0)) || {
		echo "$((lost - 1))" >"$work/lost-$1"
		return 1
	}
}

# A phone that shows the part of the screen at the position, moves it with a swipe and records each command.
adb() {
	local position
	position=$(<"$work/position")
	echo "$*" >>"$work/calls"
	[[ $* != "shell input tap"* ]] || echo "${dumps_lost_by_tap:-0}" >"$work/lost-dump"
	case "$*" in
	"shell uiautomator dump"*) arrives dump ;;
	"exec-out cat"*)
		cat "$work/screen-$position.xml"
		case ${moves:-} in
		once) ! arrives move || sed --in-place 's/\[40,700\]\[360,760\]/[40,637][360,697]/' "$work/screen-2.xml" ;;
		always) sed --in-place 's/\[40,700\]/[40,higher]/; s/\[40,600\]/[40,700]/; s/higher/600/' "$work/screen-2.xml" ;;
		esac
		;;
	"shell input swipe"*)
		if (($5 > $7)); then position=$((position < 2 ? position + 1 : 2)); else position=$((position > 0 ? position - 1 : 0)); fi
		echo "$position" >"$work/position"
		;;
	"shell input tap 200 150") ! arrives tap || sed --in-place 's/focused="false"/focused="true"/' "$work/screen-0.xml" ;;
	"shell input tap 200 320")
		if arrives switch; then
			sed --in-place 's/checked="false"/checked="true"/' "$work/screen-0.xml"
		else
			sed --in-place 's/Sign in/Sign in again/' "$work/screen-0.xml"
		fi
		;;
	"shell input tap 200 730" | "shell input tap 200 667") ! arrives tap || sed --in-place 's/"Sign in" resource/"Please wait" resource/' "$work/screen-2.xml" ;;
	"shell input text"*) ! arrives text || sed --in-place "s/text=\"\" focused/text=\"${shown:-${4//\'/}}\" focused/" "$work/screen-0.xml" ;;
	"shell cmd statusbar collapse") ! arrives collapse || sed --in-place "/Shade/,/isVisible/s/true/false/" "$work/windows" ;;
	"shell dumpsys window") cat "$work/windows" ;;
	"shell dumpsys connectivity") arrives network && echo "Active default network: none" || echo "Active default network: 100" ;;
	"shell pidof"*) arrives process && echo "${process:-1234}" || echo ended ;;
	"shell am get-config") cat "$work/config" ;;
	"shell ime list -s")
		cat "$work/keyboards"
		# An input method can appear after the others are gone.
		[[ -s $work/keyboards || ! -f $work/late-keyboards ]] || mv "$work/late-keyboards" "$work/keyboards"
		;;
	"shell pm disable-user --user 0"*) [[ ${keyboards:-} = stay ]] || sed --in-place "\\|^$6/|d" "$work/keyboards" ;;
	"shell start") sed --in-place "s/de-rDE/${new_language:-en-rUS}/" "$work/config" ;;
	esac
}
sleep() { :; }
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$work/calls"; }
times() { echo "=$(grep --count --line-regexp --fixed-strings -- "$1" "$work/calls")="; }

# shade <true or false> writes the windows as Android 17 prints them, with a notification shade that is visible or not.
shade() {
	cat >"$work/windows" <<-DUMP
		WINDOW MANAGER WINDOWS (dumpsys window windows)
		  Window #0 Window{5f423dc u0 NotificationShade}:
		    mHasSurface=$1 isReadyForDisplay()=$1 mWindowRemovalAllowed=false
		      Surface: shown=$1    isOnScreen=$1
		    isVisible=$1
		  Window #1 Window{47b2ba3 u0 ${focus:-org.example.app/org.example.app.MainActivity}}:
		    isVisible=true
		  mCurrentFocus=Window{47b2ba3 u0 ${focus:-org.example.app/org.example.app.MainActivity}}
	DUMP
}

# phone <screen> <event> <number> gives a phone that nobody has touched and that loses this number of events.
mkdir "$work/untouched"
cp "$work"/screen-*.xml "$work/untouched"
phone() {
	cp "$work"/untouched/* "$work"
	rm -f "$work/calls" "$work"/lost-*
	echo "$1" >"$work/position"
	echo "$3" >"$work/lost-$2"
}

prints "e2e: finds a description" "350 90" center "$(labelled Settings)" "$work/screen-1.xml"
refuses "e2e: does not swipe without the order" "not on the screen after 2 seconds" tap Settings
passes "e2e: stays at the start" grep --quiet --line-regexp 0 "$work/position"
passes "e2e: swipes to a tag at the end" tap_tag login_submit
passes "e2e: taps the button and not the title above it" called "shell input tap 200 730"
passes "e2e: swipes inside the window" called "shell input swipe 200 500 200 300 400"
passes "e2e: goes back to a tag above" write_tag profile_name Stack
passes "e2e: taps the field" called "shell input tap 200 150"
passes "e2e: writes the text" called "shell input text 'Stack'"
passes "e2e: sees the text in the field" grep --quiet 'text="Stack"' "$work/ui.xml"

phone 2 tap 0
passes "e2e: accepts a tap that changes the screen" tap_tag login_submit
prints "e2e: does not repeat a tap that changed the screen" "=1=" times "shell input tap 200 730"
phone 2 tap 1
passes "e2e: repeats a tap that did not arrive" tap_tag login_submit
prints "e2e: taps until the screen changes" "=2=" times "shell input tap 200 730"
phone 2 tap 9
refuses "e2e: names a tap that never arrives" "the tap on $(tagged login_submit) had no effect" tap_tag login_submit
prints "e2e: taps three times at most" "=3=" times "shell input tap 200 730"
# The layout moves after the first dump, for example when the bars of Android arrive.
phone 2 move 0
moves=once passes "e2e: waits until the element stands still" tap_tag login_submit
prints "e2e: taps the last place of an element that moved" "=1=" times "shell input tap 200 667"
prints "e2e: does not tap the first place" "=0=" times "shell input tap 200 730"
phone 2 move 0
moves=always refuses "e2e: names an element that never stands still" "does not stand still: $(tagged login_submit)" tap_tag login_submit
# uiautomator gives no dump until the screen stands still.
phone 2 tap 0
dumps_lost_by_tap=5 passes "e2e: waits for a screen that moves after the tap" tap_tag login_submit
prints "e2e: does not tap while the screen moves" "=1=" times "shell input tap 200 730"

phone 0 text 1
refuses "e2e: names a field without the text" "not on the screen after 2 seconds: the text for $(tagged profile_name)" write_tag profile_name Stack
prints "e2e: does not type a text twice" "=1=" times "shell input text 'Stack'"
phone 0 tap 0
sed --in-place 's/focused="false"/focused="true"/' "$work/screen-0.xml"
passes "e2e: writes into a field that has the focus" write_tag profile_name Stack
prints "e2e: does not tap a field that has the focus" "=0=" times "shell input tap 200 150"
phone 0 tap 0
# with_switch <true or false> adds a switch in that state to the first part of the screen.
with_switch() {
	local switch="resource-id=\"profile_user_certificates\" checkable=\"true\" checked=\"$1\""
	sed --in-place "s|</node>|<node text=\"\" $switch content-desc=\"\" bounds=\"[20,300][380,340]\" /></node>|" "$work/screen-0.xml"
}
# The first tap changes the screen, but not the switch.
phone 0 switch 1
with_switch false
passes "e2e: turns on a switch after a tap that only changed the screen" switch_on profile_user_certificates
prints "e2e: taps a switch until the phone shows it on" "=2=" times "shell input tap 200 320"
phone 0 switch 9
with_switch false
refuses "e2e: names a switch that stays off" "the switch profile_user_certificates is off after 3 taps" switch_on profile_user_certificates
prints "e2e: taps a switch three times at most" "=3=" times "shell input tap 200 320"
phone 0 tap 0
with_switch true
passes "e2e: accepts a switch that is on" switch_on profile_user_certificates
prints "e2e: does not tap a switch that is on" "=0=" times "shell input tap 200 320"
phone 0 tap 0
printf '%s\n' com.example.keys/.Keyboard com.example.voice/.Typing >"$work/keyboards"
passes "e2e: leaves the phone without a keyboard" no_keyboard
passes "e2e: disables the app of each input method" called "shell pm disable-user --user 0 com.example.voice"
echo com.example.late/.Keyboard >"$work/late-keyboards"
passes "e2e: waits for a keyboard that appears late" no_keyboard
passes "e2e: disables the app of the late keyboard" called "shell pm disable-user --user 0 com.example.late"
printf '%s\n' com.example.keys/.Keyboard >"$work/keyboards"
keyboards=stay refuses "e2e: names an input method that stays" "still enabled: com.example.keys/.Keyboard" no_keyboard
phone 0 tap 0
sed --in-place 's/password="false"/password="true"/' "$work/screen-0.xml"
shown=••••• passes "e2e: accepts the dots of a password" write_tag profile_name Stack
phone 0 tap 0
sed --in-place 's/password="false"/password="true"/' "$work/screen-0.xml"
shown=•••• refuses "e2e: refuses a password with a missing character" "the text for" write_tag profile_name Stack
has_no_password() { ! grep --quiet Stack "$work/output"; }
passes "e2e: does not print the text that it writes" has_no_password

phone 0 tap 0
cat >"$work/ui.xml" <<-XML
	<hierarchy><node text="Sign in" resource-id="login_submit" content-desc=""><node text="" content-desc="Go back" />
	<node text="Failed with eyJhbGciOi.secret" password="false" /><node text="dragon" password="true" resource-id="login_password" />
	<node text="two&#10;lines" /></node></hierarchy>
XML
prints "e2e: prints the tags and texts of the screen in one line without a secret" \
	'the screen has: Sign in | login_submit | Go back | Failed with <redacted> | login_password | two&#10;lines' on_screen
rm "$work/ui.xml"
prints "e2e: says that there is no screen" "the screen has: nothing" on_screen

phone 0 collapse 2
shade true
passes "e2e: waits until System UI has closed the shade" wait_for_input
prints "e2e: asks again when System UI did not close the shade" "=3=" times "shell cmd statusbar collapse"
phone 0 process 2
echo 1 >"$work/lost-collapse"
shade true
passes "e2e: waits for an app that Android has not started yet" wait_for_input
process=ended refuses "e2e: names an app that does not start" "has no process after 2 seconds" wait_for_input
phone 0 network 2
passes "e2e: waits until Android has no network" wait_for_no_network
prints "e2e: asks for the network until it is gone" "=3=" times "shell dumpsys connectivity"
phone 0 network 999999
refuses "e2e: names a network that stays" "still has a network after 2 seconds" wait_for_no_network
phone 0 collapse 999999
shade true
refuses "e2e: names an open shade" "not ready for a tap after 2 seconds: the notification shade covers the app" wait_for_input
# e2e.sh starts an emulator, so the test takes only these functions from it.
eval "$(function_of e2e.sh open_app)"
eval "$(function_of e2e.sh run_query)"
refuses "e2e: ends a step when the phone is not ready" "the notification shade covers the app" run_query
prints "e2e: does not go on without a phone that is ready" "=0=" times "shell uiautomator dump /sdcard/ui.xml"
phone 0 collapse 999999
sed --in-place '/NotificationShade/,/isVisible/d' "$work/windows"
refuses "e2e: names a System UI without a shade" "seconds: System UI has not started" wait_for_input
phone 0 collapse 0
for focus in "Application Not Responding: com.android.systemui" org.example.app.foss/org.example.app.MainActivity; do
	shade false
	refuses "e2e: names the window $focus" "seconds: the focus is on Window{47b2ba3 u0 $focus}" wait_for_input
done
phone 0 collapse 0
unset focus

refuses "e2e: refuses a text that never appears" "not on the screen after 2 seconds" see "Signed in as local"
echo 0 >"$work/position"
passes "e2e: finds a part of a description, which is where a chart has its values" see_part "etting" swipe
refuses "e2e: refuses a part that never appears" 'not on the screen after 2 seconds: a text with "56.8%"' see_part "56.8%"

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
focus=com.example.launcher/.Launcher shade false
refuses "e2e: names a crash at the start of the app" "org.example.app crashed" wait_for_input
phone 0 text 1
refuses "e2e: names a crash while it writes" "org.example.app crashed" write_tag profile_name Stack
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
