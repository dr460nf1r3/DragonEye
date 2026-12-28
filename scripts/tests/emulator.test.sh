#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The two commands of the SDK write down how they were called, and avdmanager makes a device as the real one does.
# The phone and the watch have an SDK of their own, so each command also says from which SDK it is.
for kind in phone wear; do
	mkdir -p "$work/$kind/bin"
	cat >"$work/$kind/bin/avdmanager" <<'SH'
#!/bin/sh
echo "$(basename "$(dirname "$(dirname "$0")")") avdmanager $*" >>"$CALLS"
touch "$ANDROID_AVD_HOME/$4.ini"
mkdir -p "$ANDROID_AVD_HOME/$4.avd"
echo hw.lcd.circular=false >"$ANDROID_AVD_HOME/$4.avd/config.ini"
SH
	cat >"$work/$kind/bin/emulator" <<'SH'
#!/bin/sh
echo "$(basename "$(dirname "$(dirname "$0")")") emulator $* in $ANDROID_HOME" >>"$CALLS"
SH
	chmod +x "$work/$kind/bin/avdmanager" "$work/$kind/bin/emulator"
done
export CALLS=$work/calls DRAGONEYE_KVM=$work/kvm ANDROID_AVD_HOME=$work/avd phone_sdk=$work/phone wear_sdk=$work/wear
export phone_image='system-images;android-37.2;google_apis;x86_64'
export wear_image='system-images;android-37.2;android-wear-signed;x86_64'
sdk=libexec/android-sdk

start() { bash "$scripts/emulator.sh" "$@"; }
called() { grep --quiet --line-regexp --fixed-strings -- "$1" "$CALLS"; }

refuses "emulator: names the missing KVM" "needs KVM" start
passes "emulator: starts nothing without KVM" test ! -e "$CALLS"
passes "emulator: makes no device without KVM" test ! -e "$ANDROID_AVD_HOME"

touch "$DRAGONEYE_KVM"
passes "emulator: starts with KVM" start -no-window
passes "emulator: makes the device from the image of the SDK" \
	called "phone avdmanager create avd --name dragoneye-37.2 --package $phone_image --device pixel_7"
passes "emulator: starts the device with the given options" \
	called "phone emulator -avd dragoneye-37.2 -no-window in $phone_sdk/$sdk"

passes "emulator: starts a second time" start
passes "emulator: keeps the device" test "$(grep --count avdmanager "$CALLS")" = 1

passes "emulator: starts a watch" start wear -no-window
passes "emulator: makes the watch from the image of its own SDK" \
	called "wear avdmanager create avd --name dragoneye-wear-37.2 --package $wear_image --device wearos_large_round"
passes "emulator: starts the watch with the other options" \
	called "wear emulator -avd dragoneye-wear-37.2 -no-window in $wear_sdk/$sdk"
passes "emulator: the watch has a round display" \
	grep --quiet --line-regexp hw.lcd.circular=true "$ANDROID_AVD_HOME/dragoneye-wear-37.2.avd/config.ini"
