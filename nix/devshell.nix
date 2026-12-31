{
  pkgs,
  android,
  stack,
  jscpd,
  treefmtWrapper,
  preCommitHook,
}:
let
  inherit (import ./java.nix { inherit pkgs; }) jdk gradle;

  release = pkgs.writeShellApplication {
    name = "release";
    runtimeInputs = [
      pkgs.git
      pkgs.git-cliff
    ];
    text = ''
      root=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
      exec "$root/scripts/release.sh" "$@"
    '';
  };
in
pkgs.mkShell {
  packages = [
    jdk
    gradle
    android.sdk
    jscpd
    pkgs.kotlin-language-server
    pkgs.ktlint
    pkgs.nixfmt
    pkgs.statix
    pkgs.deadnix
    pkgs.git-cliff
    pkgs.nodejs
    pkgs.actionlint
    pkgs.curl
    pkgs.crane
    pkgs.fdroidserver
    pkgs.gh
    pkgs.jq
    pkgs.libxml2
    pkgs.yq-go
    release
    treefmtWrapper
  ]
  ++ builtins.attrValues stack;

  JAVA_HOME = jdk.home;
  ANDROID_HOME = android.home;
  ANDROID_SDK_ROOT = android.home;
  # Gradle downloads an aapt2 that does not run on NixOS.
  GRADLE_OPTS = "-Dorg.gradle.project.android.aapt2FromMavenOverride=${android.home}/build-tools/${android.buildToolsVersion}/aapt2";

  shellHook = ''
    ${preCommitHook}
  '';
}
