{
  pkgs,
  self,
  src,
  treefmt,
  duplication,
  secrets,
  android,
}:
let
  pipelineTools = [
    pkgs.actionlint
    pkgs.git
    pkgs.jq
    pkgs.shellcheck
    pkgs.yq-go
  ];
in
{
  formatting = treefmt.config.build.check self;

  file-size = pkgs.runCommand "check-file-size" { } ''
    cd ${src}
    ${pkgs.bash}/bin/bash ${src}/scripts/check-file-size.sh .
    touch $out
  '';

  duplication = pkgs.runCommand "check-duplication" { } ''
    cd ${src}
    ${pkgs.lib.getExe duplication}
    touch $out
  '';

  secrets = pkgs.runCommand "check-secrets" { } ''
    ${pkgs.lib.getExe secrets} filesystem ${src}
    touch $out
  '';

  renovate =
    pkgs.runCommand "check-renovate" { nativeBuildInputs = pipelineTools ++ [ pkgs.renovate ]; }
      ''
        cd ${src}
        renovate-config-validator --strict
        ${pkgs.bash}/bin/bash ${src}/scripts/check-renovate.sh .
        touch $out
      '';

  pipeline = pkgs.runCommand "check-pipeline" { nativeBuildInputs = pipelineTools; } ''
    ${pkgs.bash}/bin/bash ${src}/scripts/check-pipeline.sh ${src}
    touch $out
  '';

  scripts =
    pkgs.runCommand "check-scripts"
      {
        nativeBuildInputs = pipelineTools ++ [
          pkgs.fdroidserver
          pkgs.git-cliff
          pkgs.jdk21
          pkgs.libxml2
        ];
        ANDROID_HOME = android.home;
      }
      ''
        cp -r ${src} repository
        chmod -R u+w repository
        patchShebangs repository/scripts
        repository/scripts/tests/run.sh
        touch $out
      '';

  docs = pkgs.runCommand "check-docs" { nativeBuildInputs = [ pkgs.mdbook ]; } ''
    bash ${src}/scripts/check-docs-images.sh ${src}
    bash ${src}/scripts/check-install-page.sh ${src}
    mdbook build --dest-dir $out ${src}/docs
    # The book must have the images and not the links to them.
    [ -z "$(find $out -type l)" ]
    diff --recursive ${src}/docs/src/images $out/images
  '';
}
// pkgs.lib.optionalAttrs pkgs.stdenv.hostPlatform.isLinux {
  relay = import ./relay-test.nix {
    inherit pkgs;
    relayModule = self.nixosModules.relay;
  };
}
