# The development shell and the test stack build with the same Gradle.
{ pkgs }:
rec {
  jdk = pkgs.jdk21;
  gradle = pkgs.gradle_9.override { java = jdk; };
}
