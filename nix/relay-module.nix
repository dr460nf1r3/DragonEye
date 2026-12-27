# The relay as a service of NixOS.
{
  config,
  lib,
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
    access-token = cfg.accessTokenFile;
  }
  // lib.optionalAttrs (cfg.fcm != null) {
    fcm-service-account = cfg.fcm.serviceAccountFile;
    fcm-app = cfg.fcm.appFile;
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
      description = "Devices that can register for push messages.";
    };

    alertmanagerUrl = mkOption {
      type = types.nullOr types.str;
      default = null;
      example = "http://127.0.0.1:9093";
      description = "Alertmanager without a login. Without it, the history misses the alerts that a silence hides.";
    };

    webhookSecretFile = secretFile "File with the secret that Alertmanager sends, with 32 characters or more.";

    accessTokenFile = secretFile "File with the access token of the app, with 32 characters or more.";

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

    systemd.services.${name} = {
      description = "DragonEye relay";
      after = [ "network.target" ];
      wantedBy = [ "multi-user.target" ];

      environment = {
        DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE = "${credentials}/webhook-secret";
        DRAGONEYE_RELAY_ACCESS_TOKEN_FILE = "${credentials}/access-token";
        DRAGONEYE_RELAY_DATABASE = cfg.database;
        DRAGONEYE_RELAY_HOST = cfg.host;
        DRAGONEYE_RELAY_PORT = toString cfg.port;
        DRAGONEYE_RELAY_RETENTION_DAYS = toString cfg.retentionDays;
        DRAGONEYE_RELAY_MAX_DEVICES = toString cfg.maxDevices;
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
