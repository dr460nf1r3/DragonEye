# shellcheck shell=bash
# Finds and taps what a user sees on the emulator. scripts/e2e.sh sources this file.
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

# find_on_screen <xpath> <swipe or stay> waits for a node and prints its middle. A swipe that changes nothing is the end
# of the screen, and the search then goes the other way.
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
		sleep 1
	done
	echo "e2e: not on the screen after $ui_timeout seconds: $1" >&2
	return 1
}

see() { find_on_screen "$(labelled "$1")" stay >/dev/null; }

# tap_on <xpath> <swipe or stay>
tap_on() {
	local point x y
	point=$(find_on_screen "$1" "$2") || return
	read -r x y <<<"$point"
	adb shell input tap "$x" "$y"
}

# tap <text> [swipe]
tap() { tap_on "$(labelled "$1")" "${2:-stay}"; }

# tap_tag <tag>
tap_tag() { tap_on "$(tagged "$1")" swipe; }

# type_text <text>
type_text() { adb shell input text "'$1'"; }

# write <label of the field> <text> [swipe]
write() { tap "$1" "${3:-stay}" && type_text "$2"; }

# write_tag <tag> <text>
write_tag() { tap_tag "$1" && type_text "$2"; }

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
