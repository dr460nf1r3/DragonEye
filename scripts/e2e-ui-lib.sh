# shellcheck shell=bash
# Finds and taps what a user sees on the emulator. scripts/e2e.sh sources this file.
: "${evidence:?}" "${ui_timeout:?}"

# center <xpath> <file> prints the middle of the last node in a dump of uiautomator that the XPath matches.
center() {
	local bounds
	bounds=$(xmllint --xpath "string(($1)[last()]/@bounds)" "$2" 2>/dev/null) || return 1
	[[ $bounds =~ ^\[(-?[0-9]+),(-?[0-9]+)\]\[(-?[0-9]+),(-?[0-9]+)\]$ ]] || return 1
	echo "$(((BASH_REMATCH[1] + BASH_REMATCH[3]) / 2)) $(((BASH_REMATCH[2] + BASH_REMATCH[4]) / 2))"
}

# labelled <text> prints the XPath of the nodes that show the text or describe themselves with it.
labelled() { echo "//node[@text=\"$1\" or @content-desc=\"$1\"]"; }

# uiautomator gives no dump while something moves on the screen, so a failed dump is not an error.
dump_screen() {
	adb shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1 && adb exec-out cat /sdcard/ui.xml >"$evidence/ui.xml"
}

# find_on_screen <xpath> <swipe or stay> waits for a node and prints its middle.
find_on_screen() {
	local deadline=$((SECONDS + ui_timeout))
	while ((SECONDS < deadline)); do
		if dump_screen; then
			center "$1" "$evidence/ui.xml" && return
			# Half of the screen from bottom to top, so nothing between two dumps is skipped.
			[[ $2 = stay ]] || adb shell input swipe 500 1500 500 900 400
		fi
		sleep 1
	done
	echo "e2e: not on the screen after $ui_timeout seconds: $1" >&2
	return 1
}

see() { find_on_screen "$(labelled "$1")" stay >/dev/null; }

# tap <text> [swipe]
tap() {
	local point x y
	point=$(find_on_screen "$(labelled "$1")" "${2:-stay}") || return
	read -r x y <<<"$point"
	adb shell input tap "$x" "$y"
}

# write <label of the field> <text> [swipe]
write() {
	tap "$1" "${3:-stay}" || return
	adb shell input text "'$2'"
}
