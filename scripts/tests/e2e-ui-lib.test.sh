#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
evidence=$work ui_timeout=2
# shellcheck source=scripts/e2e-ui-lib.sh
source "$scripts/e2e-ui-lib.sh"

cat >"$work/screen.xml" <<'XML'
<?xml version='1.0' encoding='UTF-8' standalone='yes' ?>
<hierarchy rotation="0">
  <node text="Sign in" content-desc="" bounds="[0,100][1080,200]">
    <node text="" content-desc="Settings" bounds="[900,40][1000,140]" />
    <node text="Sign in" content-desc="" bounds="[40,2000][1040,2100]" />
  </node>
</hierarchy>
XML

# A phone that shows the screen and records the taps.
adb() {
	case "$*" in
	"exec-out cat"*) cat "$work/screen.xml" ;;
	"shell input"*) echo "$*" >>"$work/input" ;;
	esac
}

prints "e2e: finds a description" "950 90" center "$(labelled Settings)" "$work/screen.xml"
passes "e2e: taps the button and not the title above it" tap "Sign in"
prints "e2e: the tap is in the middle of the button" "shell input tap 540 2050" cat "$work/input"
refuses "e2e: refuses a text that never appears" "not on the screen after 2 seconds" see "Signed in as local"
