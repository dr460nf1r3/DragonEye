# shellcheck shell=bash
# Embedded into the command of `nix run .#emulator` by nix/emulator.nix. Starts Android, on a device that it makes
# at the first start. The first argument `wear` starts a watch instead of a phone, from an SDK of its own.
set -euo pipefail

# macOS has another accelerator, which needs no permission.
kvm=${DRAGONEYE_KVM:-/dev/kvm}
if [ "$(uname)" = Linux ] && ! { [ -r "$kvm" ] && [ -w "$kvm" ]; }; then
	echo "emulator: the emulator needs KVM, and $kvm is missing or not permitted for $(id --user --name)." >&2
	echo "Turn on the virtualization in the firmware, and add your user to the group kvm." >&2
	exit 1
fi

kind=phone name=dragoneye device=pixel_7
if [ "${1:-}" = wear ]; then
	kind=wear name=dragoneye-wear device=wearos_large_round
	shift
fi
sdk=${kind}_sdk image=${kind}_image
sdk=${!sdk:?run it with nix run .#emulator} image=${!image:?run it with nix run .#emulator}
export ANDROID_HOME=$sdk/libexec/android-sdk PATH=$sdk/bin:$PATH

root=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
export ANDROID_AVD_HOME=${ANDROID_AVD_HOME:-$root/.dev/avd}
mkdir -p "$ANDROID_AVD_HOME"

# A new version of Android in the SDK gets a new device, because the old one needs its old image.
version=${image#*;android-}
name=$name-${version%%;*}
if [ ! -e "$ANDROID_AVD_HOME/$name.ini" ]; then
	echo "Making the device $name in $ANDROID_AVD_HOME"
	avdmanager create avd --name "$name" --package "$image" --device "$device" <<<no
	# avdmanager writes that the display is a square, also for a round device.
	[ "$kind" = phone ] ||
		sed --in-place 's/^hw.lcd.circular=.*/hw.lcd.circular=true/' "$ANDROID_AVD_HOME/$name.avd/config.ini"
fi
exec emulator -avd "$name" "$@"
