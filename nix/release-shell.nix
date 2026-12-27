# The shell of the job that has the signing key. The job trusts no binary cache except cache.nixos.org, so this has
# only what signs and publishes the APKs.
{ pkgs, android }:
pkgs.mkShellNoCC {
  packages = [
    (import ./java.nix { inherit pkgs; }).jdk
    pkgs.gh
    pkgs.git
    pkgs.git-cliff
  ];

  ANDROID_HOME = android.home;
}
