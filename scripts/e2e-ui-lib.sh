# shellcheck shell=bash
# Finds and taps what a user sees on the emulator. scripts/e2e.sh sources this file and redact-lib.sh, and sets `app`.
: "${evidence:?}" "${ui_timeout:?}"

# bounds <xpath> <file> prints left, top, right and bottom of the last node in a dump of uiautomator that matches.
bounds() {
	local text
	text=$(xmllint --xpath "string(($1)[last()]/@bounds)" "$2" 2>/dev/null) || return 1
	[[ $text =~ ^\[(-?[0-9]+),(-?[0-9]+)\]\[(-?[0-9]+),(-?[0-9]+)\]$ ]] || return 1
	echo "${BASH_REMATCH[@]:1}"
}

# center <xpath> <file>
center() {
	local edges left top right bottom
	edges=$(bounds "$1" "$2") || return
	read -r left top right bottom <<<"$edges"
	echo "$(((left + right) / 2)) $(((top + bottom) / 2))"
}

# labelled <text> prints the XPath of the nodes that show the text or describe themselves with it.
labelled() { echo "//node[@text=\"$1\" or @content-desc=\"$1\"]"; }

# tagged <tag> prints the XPath of the element with a test tag, which is the same in each language of the app.
tagged() { echo "//node[@resource-id=\"$1\"]"; }

# uiautomator gives no dump while something moves on the screen, so a failed dump is not an error.
dump_screen() {
	adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb exec-out cat /sdcard/ui.xml >"$evidence/ui.xml"
}

# swipe <forward or back> moves a quarter of the window, so nothing between two dumps is skipped.
swipe() {
	local edges left top right bottom from=5 to=3
	edges=$(bounds '/hierarchy/node' "$evidence/ui.xml") || return
	read -r left top right bottom <<<"$edges"
	[ "$1" = forward ] || from=3 to=5
	local x=$(((left + right) / 2)) eighth=$(((bottom - top) / 8))
	adb shell input swipe "$x" "$((top + from * eighth))" "$x" "$((top + to * eighth))" 400
}

# crash_report prints the exception of the last crash of the app and its causes, without the lines of the stack.
crash_report() {
	[[ -f $evidence/logcat.txt ]] || return 0
	awk -v process="Process: ${app:?}, PID: " '
		(start = index($0, " AndroidRuntime: ")) == 0 { next }
		{ text = substr($0, start + 17) }
		text ~ /^FATAL EXCEPTION/ { is_ours = 0 }
		is_ours && text !~ /^[ \t]*(at |\.\.\. )/ { report = report text "\n" }
		index(text, process) == 1 { is_ours = 1; report = "" }
		END { printf "%s", report }
	' "$evidence/logcat.txt" | redact
}

# app_process prints the ID of the process of the app, or "ended" if there is none.
app_process() { adb shell "pidof ${app:?} || echo ended" | tr -d '\r'; }

# wait_for_start waits for the process of the app. `am start -W` can return before Android has made it. A crash ends the
# wait, because app_ended reports it.
wait_for_start() {
	local deadline=$((SECONDS + ui_timeout))
	while ((SECONDS < deadline)); do
		[[ $(app_process) = ended && -z $(crash_report) ]] || return 0
		sleep 1
	done
	echo "e2e: ${app:?} has no process after $ui_timeout seconds" >&2
	return 1
}

# app_ended <what the test looks for> succeeds and prints the reason if the app does not run any more. A dialog can keep
# the process after a crash, and Android can start it again, so the process alone does not show it.
app_ended() {
	local report process
	process=$(app_process)
	# The log arrives a moment after the process ended.
	[[ $process != ended ]] || sleep 2
	report=$(crash_report)
	if [[ -n $report ]]; then
		printf 'e2e: %s crashed. The test was looking for %s\n%s\n' "$app" "$1" "$report" >&2
	elif [[ $process = ended ]]; then
		echo "e2e: $app ended without an exception in the log. The test was looking for $1" >&2
	else
		return 1
	fi
}

# find_on_screen <xpath> <swipe or stay> [<name for a message>] waits for a node and prints its middle. A swipe that
# changes nothing is the end of the screen, and the search then goes the other way.
find_on_screen() {
	local deadline=$((SECONDS + ui_timeout)) direction=forward screen='' last=''
	while ((SECONDS < deadline)); do
		if dump_screen; then
			center "$1" "$evidence/ui.xml" && return
			if [[ $2 = swipe ]]; then
				screen=$(<"$evidence/ui.xml")
				if [[ $screen = "$last" ]]; then
					[[ $direction = back ]] && direction=forward || direction=back
				fi
				last=$screen
				swipe "$direction"
			fi
		fi
		! app_ended "${3:-$1}" || return 1
		sleep 1
	done
	echo "e2e: not on the screen after $ui_timeout seconds: ${3:-$1}" >&2
	return 1
}

# input_blocker prints why a tap would not reach the app, and nothing if it would. The shade is a window of System UI
# over the whole screen. System UI also uses it for the lock screen, and only hides it after it has worked through its
# own events, so a hidden shade shows that System UI has finished with the start of the phone.
input_blocker() {
	adb shell dumpsys window | tr -d '\r' | awk -v app="${app:?}" '
		/^ *Window #/ { is_shade = / NotificationShade}:$/ }
		is_shade && /^ *isVisible=/ { shade = $1 }
		sub(/^ *mCurrentFocus=/, "") { focus = $0 }
		END {
			if (shade == "") print "System UI has not started"
			else if (shade != "isVisible=false") print "the notification shade covers the app"
			else if (!index(focus, " " app "/")) print "the focus is on " focus
		}
	'
}

# wait_for_input waits until a tap reaches the app. System UI can lose the order to close the shade while it starts.
wait_for_input() {
	wait_for_start || return
	local deadline=$((SECONDS + ui_timeout)) blocker=''
	while ((SECONDS < deadline)); do
		adb shell cmd statusbar collapse
		blocker=$(input_blocker) && [[ -z $blocker ]] && return
		! app_ended "the window of the app" || return 1
		sleep 1
	done
	echo "e2e: the phone is not ready for a tap after $ui_timeout seconds: $blocker" >&2
	return 1
}

# wait_for_no_network waits until Android has taken away the network, some time after the airplane mode begins.
wait_for_no_network() {
	local deadline=$((SECONDS + ui_timeout)) state
	while ((SECONDS < deadline)); do
		state=$(adb shell dumpsys connectivity)
		[[ $state =~ "Active default network: "[0-9] ]] || return 0
		sleep 1
	done
	echo "e2e: the phone still has a network after $ui_timeout seconds" >&2
	return 1
}

see() { find_on_screen "$(labelled "$1")" stay >/dev/null; }

# see_part <part of a text> [<swipe or stay>]. A chart has no text nodes: its values are in its description.
see_part() {
	find_on_screen "//node[contains(@text, \"$1\") or contains(@content-desc, \"$1\")]" "${2:-stay}" "a text with \"$1\"" >/dev/null
}

# screen_changed <dump> waits for a screen that differs from the dump. `input tap` returns after the app has handled the
# tap, so its effect is in the first dumps. While the screen moves there is no dump, and this does not count.
screen_changed() {
	local deadline=$((SECONDS + ui_timeout)) unchanged=0
	while ((unchanged < 3 && SECONDS < deadline)); do
		if dump_screen; then
			[[ $(<"$evidence/ui.xml") = "$1" ]] || return 0
			unchanged=$((unchanged + 1))
		fi
		sleep 1
	done
	return 1
}

# still_point <xpath> <swipe or stay> prints the middle of a node as soon as two dumps in a row have it at the same place.
still_point() {
	local deadline=$((SECONDS + ui_timeout)) point last=''
	while point=$(find_on_screen "$1" "$2") || return; do
		[[ $point != "$last" ]] || break
		((SECONDS < deadline)) || {
			echo "e2e: after $ui_timeout seconds, the screen does not stand still: $1" >&2
			return 1
		}
		last=$point
		sleep 1
	done
	echo "$point"
}

# tap_on <xpath> <swipe or stay> taps again only while the screen is the one of the first tap, because a second tap on
# another screen can operate another element. Each tap must thus have an effect that a dump shows.
tap_on() {
	local point x y before attempt
	point=$(still_point "$1" "$2") || return
	read -r x y <<<"$point"
	before=$(<"$evidence/ui.xml")
	for attempt in 1 2 3; do
		adb shell input tap "$x" "$y"
		! screen_changed "$before" || return 0
	done
	echo "e2e: the tap on $1 had no effect after $attempt attempts" >&2
	return 1
}

# tap <text> [swipe]
tap() { tap_on "$(labelled "$1")" "${2:-stay}"; }

# tap_tag <tag>
tap_tag() { tap_on "$(tagged "$1")" swipe; }

# write_on <xpath of the field or its label> <text> <swipe or stay> gives the field the focus, if it does not have it,
# and types the text. A password field shows a dot for each character, so only the length can be compared.
write_on() {
	local field="$1/ancestor-or-self::node[@focused='true']"
	find_on_screen "$1" "$3" >/dev/null || return
	center "$field" "$evidence/ui.xml" >/dev/null || {
		tap_on "$1" "$3" && find_on_screen "$field" stay >/dev/null
	} || return
	adb shell input text "'$2'"
	find_on_screen "//node[@focused='true'][contains(@text, '$2') or @password='true' and string-length(@text) = ${#2}]" \
		stay "the text for $1" >/dev/null
}

# write <label of the field> <text> [swipe]
write() { write_on "$(labelled "$1")" "$2" "${3:-stay}"; }

# write_tag <tag> <text>
write_tag() { write_on "$(tagged "$1")" "$2" swipe; }

# switch_on <tag> taps a switch until the phone shows it on. A tap can change the screen without the switch, for example
# when a keyboard closes in the same moment, so only the state of the switch shows that the tap reached it.
switch_on() {
	local switch taps
	switch=$(tagged "$1")
	for taps in 0 1 2 3; do
		find_on_screen "$switch" swipe >/dev/null || return
		! center "${switch}[@checked='true']" "$evidence/ui.xml" >/dev/null || return 0
		((taps == 3)) || tap_on "$switch" swipe || return
	done
	echo "e2e: the switch $1 is off after $taps taps" >&2
	return 1
}

# no_keyboard disables the app of each input method, so that no keyboard and no dialog of a keyboard can cover a field. The
# keyboard of Google asks about its translate box before the first text. `input text` types without an input method.
# `ime disable` does not last: without an enabled input method, Android enables its defaults again at the next change of
# an app, and a phone that starts has many of them.
no_keyboard() {
	local deadline=$((SECONDS + ui_timeout)) without=0 left='' keyboard
	while ((without < 5 && SECONDS < deadline)); do
		left=$(adb shell ime list -s | tr -d '\r' | paste --serial --delimiters=' ')
		without=$((${#left} == 0 ? without + 1 : 0))
		for keyboard in $left; do adb shell pm disable-user --user 0 "${keyboard%%/*}" >/dev/null; done
		sleep 1
	done
	((without == 5)) || {
		echo "e2e: an input method is still enabled: $left" >&2
		return 1
	}
}

# on_screen prints the tags and texts of the last dump in one line. The text of a password field is not a part of it.
on_screen() {
	local texts='' line
	while IFS= read -r line; do
		line=${line#*=\"}
		[[ $line = '"' ]] || texts+="${texts:+ | }${line%\"}"
	done < <(xmllint --xpath "//node/@resource-id | //node[not(@password='true')]/@text | //node/@content-desc" \
		"$evidence/ui.xml" 2>/dev/null)
	echo "e2e: the screen has: ${texts:-nothing}" | redact
}

is_english() { [[ $(adb shell am get-config) =~ [[:space:]-]en-rUS- ]]; }

# use_english <command that waits for Android> sets the language of the phone, because the steps without a tag find
# English texts, also in the dialogs of Android. It needs adb root.
use_english() {
	is_english && return
	adb shell stop
	adb shell setprop sys.boot_completed 0
	adb shell setprop persist.sys.locale en-US
	adb shell start
	"$1"
	is_english || {
		echo "e2e: the phone does not change its language to en-US" >&2
		return 1
	}
}
