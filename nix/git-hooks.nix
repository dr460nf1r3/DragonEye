{
  pkgs,
  gitHooksLib,
  treefmt,
  duplication,
  secrets,
  src,
}:
gitHooksLib.${pkgs.stdenv.hostPlatform.system}.run {
  inherit src;
  package = pkgs.prek;
  hooks = {
    convco.enable = true;

    trufflehog = {
      enable = true;
      # The upstream entry only reports secrets that a service confirms, so it lets a private key through.
      entry = toString (
        pkgs.writeShellScript "precommit-trufflehog" ''
          set -e
          ${pkgs.lib.getExe secrets} git "file://$(git rev-parse --show-toplevel)" --since-commit HEAD
        ''
      );
    };

    treefmt = {
      enable = true;
      packageOverrides.treefmt = treefmt.config.build.wrapper;
    };

    # A clone can be between a staged file and an old one, so the hook scans the whole tree. It reads the tree from the
    # index, because an untracked copy of a file in the working directory is not a part of the commit.
    jscpd = {
      enable = true;
      entry = "scripts/on-staged-files.sh ${pkgs.lib.getExe duplication}";
      always_run = true;
      pass_filenames = false;
    };

    file-size = {
      enable = true;
      entry = "scripts/check-file-size.sh .";
      always_run = true;
      pass_filenames = false;
    };

    # Only the push knows the name that the branch has on GitHub.
    branch-name = {
      enable = true;
      entry = "scripts/check-branch-name.sh";
      stages = [ "pre-push" ];
      always_run = true;
      pass_filenames = false;
    };
  };
}
