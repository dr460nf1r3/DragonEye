# Starts Android with the emulator and the system image of the development shell.
{ pkgs, android }:
pkgs.writeShellApplication {
  name = "dragoneye-emulator";
  runtimeInputs = [
    android.sdk
    pkgs.coreutils
    pkgs.git
    pkgs.gnugrep
  ];
  text = ''
    export ANDROID_HOME=${android.home}
    system_image='system-images;android-${android.platformVersion};${android.systemImageType};${android.abi}'
    ${builtins.readFile ../scripts/emulator.sh}
  '';
}
