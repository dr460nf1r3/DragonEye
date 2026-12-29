# The website with the user documentation. npm gets each package with the checksum of package-lock.json.
{ pkgs, src }:
let
  modules = pkgs.importNpmLock.buildNodeModules {
    npmRoot = ../docs;
    inherit (pkgs) nodejs;
  };
in
pkgs.runCommand "dragoneye-docs"
  {
    nativeBuildInputs = [ pkgs.nodejs ];
    ASTRO_TELEMETRY_DISABLED = 1;
  }
  ''
    export HOME=$TMPDIR
    # The images are links to files of the other modules, so the build needs the complete source.
    cp -r ${src} source
    chmod -R u+w source
    cd source/docs
    cp -r ${modules}/node_modules node_modules
    chmod -R u+w node_modules
    npm run build
    # GitHub Pages refuses links.
    [ -z "$(find dist -type l)" ]
    cp -r dist $out
  ''
