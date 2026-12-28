# Starts Android with the emulator. The phone has the SDK of the development shell, and the watch one of its own.
{
  pkgs,
  android,
  wear,
}:
let
  imageOf = sdk: "system-images;android-${sdk.platformVersion};${sdk.systemImageType};${sdk.abi}";
in
pkgs.writeShellApplication {
  name = "dragoneye-emulator";
  runtimeInputs = [
    pkgs.coreutils
    pkgs.git
    pkgs.gnugrep
    pkgs.gnused
  ];
  runtimeEnv = {
    phone_sdk = android.sdk;
    phone_image = imageOf android;
    wear_sdk = wear.sdk;
    wear_image = imageOf wear;
  };
  text = builtins.readFile ../scripts/emulator.sh;
}
