# shellcheck shell=bash
# Shared by the scripts that prepare an Android device.

# become_root restarts adbd as root. The restart can close the connection before the answer arrives, so only the user of
# the shell shows if it worked.
become_root() {
	local deadline=$((SECONDS + ${DRAGONEYE_ROOT_TIMEOUT:-60})) answer=
	until [ "$(adb shell id -u 2>/dev/null | tr -d '\r')" = 0 ]; do
		((SECONDS < deadline)) || {
			echo "adb: the device does not give root: $answer" >&2
			return 1
		}
		answer=$(adb root 2>&1) || true
		sleep 1
	done
}
