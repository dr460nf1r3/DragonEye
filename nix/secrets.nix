# The git hook and the flake check share these flags. Without verification, a secret that
# no service confirms also fails, and no candidate leaves the machine.
{ pkgs }:
let
  # The compiler puts a hash into the names of lambdas, which can look like a key. A recording writes only names
  # of classes and functions to these files, and each new recording would remove an exemption on a line.
  excluded = pkgs.writeText "trufflehog-exclude" ''
    (^|/)app/src/main/generated/baselineProfiles/(baseline|startup)-prof\.txt$
  '';
in
pkgs.writeShellApplication {
  name = "scan-secrets";
  runtimeInputs = [ pkgs.trufflehog ];
  text = ''trufflehog "$@" --exclude-paths=${excluded} --no-verification --fail'';
}
