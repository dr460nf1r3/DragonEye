{ pkgs, treefmt-nix }:
treefmt-nix.lib.evalModule pkgs {
  projectRootFile = "flake.nix";
  programs = {
    actionlint.enable = true;
    deadnix.enable = true;
    ktlint.enable = true;
    nixfmt.enable = true;
    prettier.enable = true;
    shellcheck.enable = true;
    shfmt.enable = true;
    statix.enable = true;
  };
  settings = {
    global.excludes = [
      "*.lock"
      ".dev/**"
      "**/build/**"
      "gradlew"
      "gradlew.bat"
    ];
    formatter = {
      shellcheck.excludes = [ ".envrc" ];
      # Authelia reads this file as a Go template, which prettier cannot parse.
      prettier.excludes = [ "dev/stack/authelia.yml" ];
    };
  };
}
