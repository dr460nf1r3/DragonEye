# The git hook and the flake check share these flags. Without verification, a secret that
# no service confirms also fails, and no candidate leaves the machine.
{ pkgs }:
pkgs.writeShellApplication {
  name = "scan-secrets";
  runtimeInputs = [ pkgs.trufflehog ];
  text = ''trufflehog "$@" --no-verification --fail'';
}
