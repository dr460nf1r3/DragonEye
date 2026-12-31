# The relay as a container image for each architecture, with only the files that it opens while it runs.
{ pkgs, relay }:
let
  inherit (pkgs) lib;

  java = import ./java.nix { inherit pkgs; };

  # The name of a processor for containers, and the names for Nix and for the SQLite driver.
  architectures = {
    amd64 = {
      system = "x86_64-linux";
      driver = "x86_64";
    };
    arm64 = {
      system = "aarch64-linux";
      driver = "aarch64";
    };
  };

  # What java.net.http, the SQLite driver, Ktor and the coroutines use.
  modules = [
    "java.base"
    "java.logging"
    "java.management"
    "java.net.http"
    "java.sql"
    "jdk.crypto.ec"
    "jdk.unsupported"
  ];

  user = "65532:65532";
  state = "var/lib/dragoneye-relay";

  # The java command reads the options from this file, because the image has no shell for a start script.
  options = pkgs.writeText "relay" ''
    -Xmx128m
    -XX:-UsePerfData
    -Dorg.sqlite.lib.path=/app/native
    -cp /app/*
    org.dr460nf1r3.dragoneye.relay.MainKt
  '';

  # The files keep their paths in the Nix store, but the whole packages would add glibc, GCC and the desktop libraries.
  rootFor =
    architecture:
    { system, driver }:
    let
      target = import pkgs.path { inherit system; };
      inherit (import ./java.nix { pkgs = target; }) jre;
    in
    pkgs.runCommand "dragoneye-relay-root-${architecture}"
      {
        nativeBuildInputs = [
          pkgs.binutils-unwrapped-all-targets
          pkgs.pax-utils
          pkgs.unzip
          pkgs.zip
        ];
      }
      ''
        mkdir -p $out/app/native $out/etc $out/tmp $out/${state}
        # jlink of this machine also makes the runtime of another processor.
        ${java.jre.home}/bin/jlink --module-path ${jre.home}/jmods --add-modules ${lib.concatStringsSep "," modules} \
          --strip-java-debug-attributes --no-header-files --no-man-pages --compress zip-9 --output $out/java

        cp ${options} $out/relay
        cp ${relay}/share/dragoneye-relay/lib/*.jar $out/app
        chmod -R u+w $out
        # The driver has the library for 20 platforms, and it would write the one that it needs to /tmp.
        unzip -p $out/app/sqlite-jdbc-*.jar org/sqlite/native/Linux/${driver}/libsqlitejdbc.so \
          >$out/app/native/libsqlitejdbc.so
        zip --quiet --delete $out/app/sqlite-jdbc-*.jar 'org/sqlite/native/*'
        find $out -name '*.so' -exec strip --strip-unneeded {} +
        strip --strip-unneeded $out/java/bin/*

        # Without this file, glibc does not read /etc/hosts before it asks the DNS server.
        echo 'hosts: files dns' >$out/etc/nsswitch.conf
        find $out/java $out/app/native -type f \( -name '*.so' -o -path '*/bin/*' \) -exec lddtree --list {} + |
          grep '^${builtins.storeDir}/' | grep --invert-match "^$out/" | sort --unique >libraries
        echo ${target.glibc}/lib/locale/C.utf8 >>libraries
        tar --create --dereference --files-from=libraries | tar --extract --directory=$out
      '';

  imageFor =
    architecture: names:
    pkgs.dockerTools.buildLayeredImage {
      name = "ghcr.io/dr460nf1r3/dragoneye-relay";
      tag = relay.version;
      inherit architecture;
      includeStorePaths = false;
      extraCommands = "cp -r --no-preserve=ownership ${rootFor architecture names}/. .";
      fakeRootCommands = ''
        chmod -R u+w .
        chmod 1777 tmp
        chown ${user} ${state}
        chmod 700 ${state}
      '';
      config = {
        User = user;
        WorkingDir = "/";
        Entrypoint = [
          "java"
          "@/relay"
        ];
        Env = [
          "PATH=/java/bin"
          "LANG=C.UTF-8"
          "DRAGONEYE_RELAY_DATABASE=/${state}/history.db"
          "DRAGONEYE_RELAY_HOST=0.0.0.0"
          "DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE=/run/secrets/webhook-secret"
        ];
        ExposedPorts."9095/tcp" = { };
        Volumes."/${state}" = { };
        Labels = {
          "org.opencontainers.image.description" = relay.meta.description;
          "org.opencontainers.image.licenses" = "GPL-3.0-or-later";
          "org.opencontainers.image.source" = "https://github.com/dr460nf1r3/dragoneye";
          "org.opencontainers.image.title" = "DragonEye relay";
          "org.opencontainers.image.version" = relay.version;
        };
      };
    };
  images = lib.mapAttrs imageFor architectures;
in
{
  inherit images;

  # The registry gets exactly these bytes, so the digest of a release can be compared with a build of the same commit.
  index =
    pkgs.runCommand "dragoneye-relay-index"
      {
        nativeBuildInputs = [
          pkgs.jq
          pkgs.skopeo
        ];
      }
      (
        lib.concatStrings (
          lib.mapAttrsToList (architecture: image: ''
            skopeo --insecure-policy --tmpdir . copy docker-archive:${image} oci:$out:${architecture}
          '') images
        )
        + ''
          jq --compact-output '
            .mediaType = "application/vnd.oci.image.index.v1+json"
            | .manifests[] |= (.platform = {os: "linux", architecture: .annotations["org.opencontainers.image.ref.name"]}
              | del(.annotations))' $out/index.json >index.json
          cp index.json $out/index.json
        ''
      );
}
