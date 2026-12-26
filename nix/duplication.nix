# The git hook and the flake check both run this, so they cannot scan with different options.
{ pkgs, jscpd }:
pkgs.writeShellApplication {
  name = "check-duplication";
  runtimeInputs = [ jscpd ];
  text = "jscpd --fail-on-empty --no-tips .";
}
