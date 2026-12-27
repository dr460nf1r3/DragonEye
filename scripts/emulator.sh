# shellcheck shell=bash
# Embedded into the command of `nix run .#emulator` by nix/emulator.nix. Starts Android, on a device that it makes
# at the first start.
set -euo pipefail

# macOS has another accelerator, which needs no permission.
kvm=${DRAGONEYE_KVM:-/dev/kvm}
if [ "$(uname)" = Linux ] && ! { [ -r "$kvm" ] && [ -w "$kvm" ]; }; then
	echo "emulator: the emulator needs KVM, and $kvm is missing or not permitted for $(id --user --name)." >&2
	echo "Turn on the virtualization in the firmware, and add your user to the group kvm." >&2
	exit 1
fi

root=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
export ANDROID_AVD_HOME=${ANDROID_AVD_HOME:-$root/.dev/avd}
mkdir -p "$ANDROID_AVD_HOME"

# A new version of Android in the SDK gets a new device, because the old one needs its old image.
version=${system_image:?run it with nix run .#emulator}
version=${version#*;android-}
name=dragoneye-${version%%;*}
if [ ! -e "$ANDROID_AVD_HOME/$name.ini" ]; then
	echo "Making the device $name in $ANDROID_AVD_HOME"
	avdmanager create avd --name "$name" --package "$system_image" --device pixel_7 <<<no
fi
exec emulator -avd "$name" "$@"
