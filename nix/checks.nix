{
  pkgs,
  self,
  src,
  treefmt,
  duplication,
  secrets,
  relay,
  relayImage,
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
          pkgs.crane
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

  docs = pkgs.runCommand "check-docs" { } ''
    ${pkgs.bash}/bin/bash ${src}/scripts/check-docs-images.sh ${src}
    ${pkgs.bash}/bin/bash ${src}/scripts/check-install-page.sh ${src}
    cp -r ${import ./docs.nix { inherit pkgs src; }} $out
  '';
}
// pkgs.lib.optionalAttrs pkgs.stdenv.hostPlatform.isLinux {
  relay = import ./relay-test.nix {
    inherit pkgs;
    relayModule = self.nixosModules.relay;
  };

  relay-image = import ./relay-image-test.nix {
    inherit pkgs;
    inherit (relay) version;
    image = relayImage.images.${pkgs.go.GOARCH};
  };

  # A release publishes the index only after the signed APKs, which is too late to find an error in the other image.
  relay-image-index = relayImage.index;
}
