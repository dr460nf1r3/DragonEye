# The relay as a service of NixOS.
{
  config,
  lib,
  pkgs,
  ...
}:
let
  inherit (lib) mkOption types;
  cfg = config.services.dragoneye-relay;
  name = "dragoneye-relay";
  stateDirectory = "/var/lib/${name}";
  credentials = "/run/credentials/${name}.service";

  # systemd reads these files as root and gives the relay a copy that no other user can read.
  files = {
    webhook-secret = cfg.webhookSecretFile;
  }
  // lib.optionalAttrs (cfg.accessTokenFile != null) {
    access-token = cfg.accessTokenFile;
  }
  // lib.optionalAttrs (cfg.fcm != null) {
    fcm-service-account = cfg.fcm.serviceAccountFile;
    fcm-app = cfg.fcm.appFile;
  };

  # The settings that the service and the commands for the users share.
  shared = {
    DRAGONEYE_RELAY_DATABASE = cfg.database;
  }
  // lib.optionalAttrs (cfg.groups != { }) {
    DRAGONEYE_RELAY_GROUPS_FILE = pkgs.writeText "${name}-groups.json" (builtins.toJSON cfg.groups);
  };

  # setpriv writes nothing to the journal, which must not have the name of a user. The database belongs to the user of
  # the service, and a file that root makes next to it would stop the service.
  userCommand = pkgs.writeShellApplication {
    name = "${name}-user";
    runtimeEnv = shared;
    text = ''
      if [ "$(id -u)" != 0 ]; then
        echo "Run this command as root." >&2
        exit 1
      fi
      umask 077
      exec ${lib.getExe' pkgs.util-linux "setpriv"} --reuid ${name} --regid ${name} --clear-groups \
        ${lib.getExe cfg.package} user "$@"
    '';
  };

  # The type refuses a path literal, because Nix would copy that file to the store, which everybody can read.
  secretFile =
    description:
    mkOption {
      type = types.externalPath;
      inherit description;
    };
in
{
  options.services.dragoneye-relay = {
    enable = lib.mkEnableOption "the relay of DragonEye";

    package = mkOption {
      type = types.package;
      description = "The package of the relay.";
    };

    host = mkOption {
      type = types.str;
      default = "127.0.0.1";
      description = "Address to listen on. The relay speaks HTTP, so a reverse proxy has to add TLS.";
    };

    port = mkOption {
      type = types.port;
      default = 9095;
      description = "Port to listen on.";
    };

    database = mkOption {
      type = types.externalPath;
      default = "${stateDirectory}/history.db";
      description = "Path of the SQLite file. Another directory must exist, and the user ${name} must own it.";
    };

    retentionDays = mkOption {
      type = types.ints.between 1 36500;
      default = 30;
      description = "Days until an alert is deleted after its end.";
    };

    maxDevices = mkOption {
      type = types.ints.between 1 1000;
      default = 100;
      description = "Devices of all users that can register for push messages.";
    };

    maxDevicesPerUser = mkOption {
      type = types.ints.between 1 1000;
      default = 10;
      description = "Devices that one user can register, if the user has no limit of its own.";
    };

    groups = mkOption {
      type = types.attrsOf (types.listOf types.str);
      default = { };
      example = {
        database = [ ''team="db"'' ];
      };
      description = ''
        The groups of the users with their matchers in the notation of Alertmanager. The members only get alerts that
        match all of them, and an empty list permits all alerts. Each user of the machine can read them.
      '';
    };

    alertmanagerUrl = mkOption {
      type = types.nullOr types.str;
      default = null;
      example = "http://127.0.0.1:9093";
      description = "Alertmanager without a login. Without it, the history misses the alerts that a silence hides.";
    };

    webhookSecretFile = secretFile "File with the secret that Alertmanager sends, with 32 characters or more.";

    accessTokenFile = mkOption {
      type = types.nullOr types.externalPath;
      default = null;
      description = "File with a token that all users share, for a relay from before the users.";
    };

    fcm = mkOption {
      type = types.nullOr (
        types.submodule {
          options = {
            serviceAccountFile = secretFile "File with the key of the service account.";
            appFile = secretFile "The `google-services.json` of the Firebase project.";
          };
        }
      );
      default = null;
      description = "The Firebase project that sends the push messages of FCM.";
    };

    jvmOptions = mkOption {
      type = types.listOf types.str;
      default = [ ];
      example = [ "-Djavax.net.ssl.trustStore=/etc/dragoneye-relay/push-trust.p12" ];
      description = "Options for Java. Each user of the machine can read them.";
    };
  };

  config = lib.mkIf cfg.enable {
    users.users.${name} = {
      isSystemUser = true;
      group = name;
    };
    users.groups.${name} = { };
    environment.systemPackages = [ userCommand ];

    systemd.services.${name} = {
      description = "DragonEye relay";
      after = [ "network.target" ];
      wantedBy = [ "multi-user.target" ];

      environment =
        shared
        // {
          DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE = "${credentials}/webhook-secret";
          DRAGONEYE_RELAY_HOST = cfg.host;
          DRAGONEYE_RELAY_PORT = toString cfg.port;
          DRAGONEYE_RELAY_RETENTION_DAYS = toString cfg.retentionDays;
          DRAGONEYE_RELAY_MAX_DEVICES = toString cfg.maxDevices;
          DRAGONEYE_RELAY_MAX_DEVICES_PER_USER = toString cfg.maxDevicesPerUser;
        }
        // lib.optionalAttrs (cfg.accessTokenFile != null) {
          DRAGONEYE_RELAY_ACCESS_TOKEN_FILE = "${credentials}/access-token";
        }
        // lib.optionalAttrs (cfg.alertmanagerUrl != null) {
          DRAGONEYE_RELAY_ALERTMANAGER_URL = cfg.alertmanagerUrl;
        }
        // lib.optionalAttrs (cfg.fcm != null) {
          DRAGONEYE_RELAY_FCM_SERVICE_ACCOUNT_FILE = "${credentials}/fcm-service-account";
          DRAGONEYE_RELAY_FCM_APP_FILE = "${credentials}/fcm-app";
        }
        // lib.optionalAttrs (cfg.jvmOptions != [ ]) {
          JAVA_OPTS = lib.escapeShellArgs cfg.jvmOptions;
        };

      serviceConfig = {
        ExecStart = lib.getExe cfg.package;
        User = name;
        Group = name;
        LoadCredential = lib.mapAttrsToList (credential: file: "${credential}:${file}") files;
        StateDirectory = name;
        StateDirectoryMode = "0700";
        ReadWritePaths = lib.optional (!lib.hasPrefix "${stateDirectory}/" cfg.database) (
          dirOf cfg.database
        );
        UMask = "0077";
        Restart = "on-failure";

        # MemoryDenyWriteExecute is missing, because Java compiles its code while it runs.
        CapabilityBoundingSet = "";
        LockPersonality = true;
        NoNewPrivileges = true;
        PrivateDevices = true;
        PrivateTmp = true;
        PrivateUsers = true;
        ProcSubset = "pid";
        ProtectClock = true;
        ProtectControlGroups = true;
        ProtectHome = true;
        ProtectHostname = true;
        ProtectKernelLogs = true;
        ProtectKernelModules = true;
        ProtectKernelTunables = true;
        ProtectProc = "invisible";
        ProtectSystem = "strict";
        RemoveIPC = true;
        RestrictAddressFamilies = [
          "AF_INET"
          "AF_INET6"
          "AF_UNIX"
        ];
        RestrictNamespaces = true;
        RestrictRealtime = true;
        RestrictSUIDSGID = true;
        SystemCallArchitectures = "native";
        SystemCallErrorNumber = "EPERM";
        SystemCallFilter = [
          "@system-service"
          "~@privileged"
        ];
      };
    };
  };
}
