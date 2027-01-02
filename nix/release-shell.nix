# The shell of the job that has the signing key. The job trusts no binary cache except cache.nixos.org, so this has
# only what signs and publishes the APKs, the image and the package of the relay. fdroidserver builds the F-Droid repository.
{ pkgs, android }:
pkgs.mkShellNoCC {
  packages = [
    (import ./java.nix { inherit pkgs; }).jdk
    pkgs.crane
    pkgs.curl
    pkgs.fdroidserver
    pkgs.gh
    pkgs.git
    pkgs.git-cliff
    pkgs.gradient-cli
    pkgs.jq
  ];

  ANDROID_HOME = android.home;
}
