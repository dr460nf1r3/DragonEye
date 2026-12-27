# The relay as a package. Gradle runs offline in the sandbox, with the files that relay-deps.json lists.
{ pkgs }:
let
  inherit (pkgs) lib;
  inherit (import ./java.nix { inherit pkgs; }) jdk gradle jre;

  root = ../.;
  # Gradle configures each project of the settings, but it compiles only the relay and the modules that it uses.
  modules = [
    ../relay
    ../core/alerts
    ../core/health
    ../core/model
    ../core/notify
  ];
  sources = map (module: lib.path.append module "src/main") modules;
in
pkgs.stdenv.mkDerivation (_finalAttrs: {
  pname = "dragoneye-relay";
  version = lib.head (
    builtins.match ''.*versionName = "([^"]+)".*'' (builtins.readFile ../app/build.gradle.kts)
  );

  src = lib.fileset.toSource {
    inherit root;
    fileset = lib.fileset.unions (
      [
        (lib.fileset.fileFilter (file: file.hasExt "kts") root)
        ../build-logic/src/main
        ../gradle
        ../gradle.properties
      ]
      ++ sources
    );
  };

  nativeBuildInputs = [
    gradle
    pkgs.makeWrapper
  ];

  # The hooks of Gradle in nixpkgs answer each download with a file of this cache.
  mitmCache = pkgs.mitm-cache.fetch {
    name = "dragoneye-relay-deps";
    data = lib.mapAttrs (_: hash: { inherit hash; }) (lib.importJSON ./relay-deps.json);
  };
  gradleBuildTask = ":relay:installDist";
  gradleFlags = [
    "--configure-on-demand"
    "-Dorg.gradle.java.home=${jdk.home}"
  ];

  installPhase = ''
    runHook preInstall
    mkdir -p $out/share
    cp -r relay/build/install/dragoneye-relay $out/share/dragoneye-relay
    makeWrapper $out/share/dragoneye-relay/bin/dragoneye-relay $out/bin/dragoneye-relay \
      --set JAVA_HOME ${jre.home}
    runHook postInstall
  '';

  meta = {
    description = "Alert history and push messages for DragonEye";
    license = lib.licenses.gpl3Plus;
    mainProgram = "dragoneye-relay";
    platforms = lib.platforms.unix;
    sourceProvenance = with lib.sourceTypes; [
      fromSource
      binaryBytecode # The libraries from Maven.
    ];
  };
})
