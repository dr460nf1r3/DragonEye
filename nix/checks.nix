{
  pkgs,
  self,
  src,
  treefmt,
  duplication,
  secrets,
}:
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

  renovate = pkgs.runCommand "check-renovate" { nativeBuildInputs = [ pkgs.renovate ]; } ''
    cd ${src}
    renovate-config-validator --strict
    touch $out
  '';

  docs = pkgs.runCommand "check-docs" { nativeBuildInputs = [ pkgs.mdbook ]; } ''
    mdbook build --dest-dir $out ${src}/docs
  '';
}
