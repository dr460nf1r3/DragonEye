{ pkgs }:
let
  inherit (pkgs.stdenv.hostPlatform) system isDarwin;

  platformVersion = "37.2";
  buildToolsVersion = "37.0.0";
  # Android 37.2 has no plain google_apis image, only this one with 16 KB memory pages.
  systemImageType = "google_apis_ps16k";
  abi = if isDarwin then "arm64-v8a" else "x86_64";

  # The emulator has no build for aarch64-linux.
  withEmulator = system == "x86_64-linux" || isDarwin;

  composition = pkgs.androidenv.composeAndroidPackages {
    platformVersions = [ platformVersion ];
    buildToolsVersions = [ buildToolsVersion ];
    includeEmulator = withEmulator;
    includeSystemImages = withEmulator;
    systemImageTypes = [ systemImageType ];
    abiVersions = [ abi ];
    includeCmake = false;
    includeNDK = false;
  };
  sdk = composition.androidsdk;
in
{
  inherit
    sdk
    platformVersion
    buildToolsVersion
    systemImageType
    abi
    withEmulator
    ;
  home = "${sdk}/libexec/android-sdk";
}
