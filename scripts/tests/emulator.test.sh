#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The two commands of the SDK write down how they were called, and avdmanager makes a device as the real one does.
mkdir -p "$work/bin" "$work/home"
cat >"$work/bin/avdmanager" <<'SH'
#!/bin/sh
echo "avdmanager $*" >>"$CALLS"
touch "$ANDROID_AVD_HOME/$4.ini"
SH
cat >"$work/bin/emulator" <<'SH'
#!/bin/sh
echo "emulator $*" >>"$CALLS"
SH
chmod +x "$work/bin/avdmanager" "$work/bin/emulator"
export PATH=$work/bin:$PATH CALLS=$work/calls DRAGONEYE_KVM=$work/kvm
export system_image='system-images;android-37.2;google_apis;x86_64' ANDROID_AVD_HOME=$work/avd

start() { bash "$scripts/emulator.sh" "$@"; }
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$CALLS"; }

refuses "emulator: names the missing KVM" "needs KVM" start
passes "emulator: starts nothing without KVM" test ! -e "$CALLS"
passes "emulator: makes no device without KVM" test ! -e "$ANDROID_AVD_HOME"

touch "$DRAGONEYE_KVM"
passes "emulator: starts with KVM" start -no-window
passes "emulator: makes the device from the image of the SDK" \
	called "avdmanager create avd --name dragoneye-37.2 --package $system_image --device pixel_7"
passes "emulator: starts the device with the given options" called "emulator -avd dragoneye-37.2 -no-window"

passes "emulator: starts a second time" start
passes "emulator: keeps the device" test "$(grep --count avdmanager "$CALLS")" = 1
