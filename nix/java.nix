# The development shell, the test stack and the package of the relay use the same Java and Gradle.
{ pkgs }:
rec {
  jdk = pkgs.jdk21;
  # Runs the relay. It has no desktop libraries.
  jre = pkgs.jdk21_headless;
  gradle = pkgs.gradle_9.override { java = jdk; };
}
