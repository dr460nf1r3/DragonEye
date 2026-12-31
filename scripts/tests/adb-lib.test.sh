#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/adb-lib.sh
source "$scripts/adb-lib.sh"
export DRAGONEYE_ROOT_TIMEOUT=3

# A phone whose adbd closes the first connections, as the file closed says, and then runs as root.
adb() {
	local closed
	closed=$(<"$work/closed")
	case "$*" in
	"shell id -u") cat "$work/user" ;;
	root)
		((closed == 0)) || {
			echo "$((closed - 1))" >"$work/closed"
			echo "adb: unable to connect for root: closed" >&2
			return 1
		}
		echo 0 >"$work/user"
		;;
	esac
}
phone() { echo "$1" >"$work/closed" && echo 2000 >"$work/user"; }

phone 0
passes "adb-lib: becomes root" become_root
passes "adb-lib: is root after it" test "$(<"$work/user")" = 0
phone 1
passes "adb-lib: tries again after a closed connection" become_root
phone 100
refuses "adb-lib: ends with the answer of a phone that never gives root" "unable to connect for root: closed" become_root
