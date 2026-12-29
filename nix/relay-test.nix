# Runs the relay in a virtual machine: as the NixOS service, and as the unit of the user documentation.
{ pkgs, relayModule }:
let
  inherit (pkgs) lib;

  # The block of the page that starts with this text, so the test fails when the page has an error.
  documented =
    start:
    let
      blocks = lib.filter lib.isString (
        builtins.split "\n```[a-z]*\n" (builtins.readFile ../docs/src/content/docs/relay.md)
      );
      matches = lib.filter (lib.hasPrefix start) blocks;
    in
    assert lib.assertMsg (
      lib.length matches == 1
    ) "docs/src/content/docs/relay.md must have one block with ${start}";
    lib.head matches;

  # What the start script of the relay needs, which another distribution has in its usual path.
  javaPath = lib.makeBinPath [
    pkgs.coreutils
    pkgs.findutils
    pkgs.gnused
    pkgs.jdk21_headless
  ];

  # The tables of version 2 with one phone.
  oldDatabase = pkgs.writeText "old.sql" ''
    CREATE TABLE occurrence (
      id INTEGER PRIMARY KEY, fingerprint TEXT NOT NULL, started_at INTEGER NOT NULL, resolved_at INTEGER,
      notified_at INTEGER NOT NULL, labels TEXT NOT NULL, annotations TEXT NOT NULL, generator_url TEXT,
      UNIQUE (fingerprint, started_at)
    ) STRICT;
    CREATE INDEX occurrence_start ON occurrence (started_at, id);
    CREATE TABLE device (id TEXT PRIMARY KEY, endpoint TEXT NOT NULL, registered_at INTEGER NOT NULL) STRICT;
    CREATE TABLE signing_key (
      id INTEGER PRIMARY KEY CHECK (id = 1), public_key TEXT NOT NULL, private_key TEXT NOT NULL
    ) STRICT;
    INSERT INTO device VALUES (
      '8d8ac610-566d-4ef0-9c22-186b2a5ed793', '{"type":"fcm","installation":"fid"}', unixepoch() * 1000
    );
    PRAGMA user_version = 2;
  '';

  module = builtins.readFile ./relay-module.nix;
  missing = lib.filter (variable: !lib.hasInfix "${variable} =" module) (
    lib.unique (
      lib.concatLists (
        lib.filter lib.isList (
          builtins.split "(DRAGONEYE_RELAY_[A-Z_]+)" (builtins.readFile ../docs/src/content/docs/relay.md)
        )
      )
    )
  );
in
assert lib.assertMsg (missing == [ ])
  "nix/relay-module.nix needs an option for ${toString missing}, which docs/src/content/docs/relay.md describes";
pkgs.testers.runNixOSTest {
  name = "relay";
  # Without KVM, for example in a cloud container, QEMU emulates the processor and the test takes some minutes.
  requiredFeatures.kvm = false;

  nodes.machine =
    { config, ... }:
    {
      imports = [ relayModule ];
      virtualisation.memorySize = 1536;
      networking.hosts."127.0.0.1" = [ "relay.example.org" ];

      # A test has no real secret. The files of a server do not come from the store.
      system.activationScripts.relaySecrets = ''
        mkdir -p /etc/dragoneye-relay
        (umask 077
        printf 'webhook%.0s' {1..5} >/etc/dragoneye-relay/webhook-secret
        printf 'access%.0s' {1..6} >/etc/access-token)
      '';

      services.dragoneye-relay = {
        enable = true;
        alertmanagerUrl = "http://127.0.0.1:9093";
        webhookSecretFile = "/etc/dragoneye-relay/webhook-secret";
        maxDevicesPerUser = 3;
        groups.database = [ ''team="db"'' ];
      };
      # An installation from before the users.
      specialisation.shared.configuration.services.dragoneye-relay.accessTokenFile = "/etc/access-token";
      system.switch.enable = true;
      # The documentation has the relay in this directory and expects a Java in the path of systemd.
      systemd.tmpfiles.settings.relay."/opt/dragoneye-relay"."L+".argument =
        "${config.services.dragoneye-relay.package}/share/dragoneye-relay";

      services.prometheus.alertmanager = {
        enable = true;
        listenAddress = "127.0.0.1";
        configuration = {
          route = {
            receiver = "relay";
            group_wait = "1s";
          };
          receivers = [
            {
              name = "relay";
              webhook_configs = [
                {
                  url = "http://127.0.0.1:9095/api/v1/webhook/alertmanager";
                  send_resolved = true;
                  http_config.authorization.credentials_file = "/run/credentials/alertmanager.service/relay";
                }
              ];
            }
          ];
        };
      };
      systemd.services.alertmanager.serviceConfig.LoadCredential =
        "relay:/etc/dragoneye-relay/webhook-secret";

      services.caddy = {
        enable = true;
        configFile = pkgs.writeText "Caddyfile" (
          "{\n\tlocal_certs\n}\n" + documented "relay.example.org {"
        );
      };

      environment.systemPackages = [
        pkgs.jq
        pkgs.openssl
        pkgs.sqlite
      ];
    };

  testScript = ''
    import json
    import shlex

    unit = "dragoneye-relay.service"
    history = "/var/lib/dragoneye-relay/history.db"
    java = "PATH=${javaPath}:$PATH"
    root = "/var/lib/caddy/.local/share/caddy/pki/authorities/local/root.crt"

    def bearer(token):
        return f"--header @<(printf 'Authorization: Bearer %s' \"$(<{token})\")"

    def alerts(token="anna.token"):
        query = """'{range: {start: (now - 3600 | todate), end: (now + 60 | todate)}}'"""
        answer = machine.succeed(
            f"curl --silent --show-error --fail --cacert {root}"
            f" {bearer(token)}"
            f' --json "$(jq -n {query})" https://relay.example.org/api/v1/history/query'
        )
        return sorted(entry["labels"]["alertname"] for entry in json.loads(answer)["occurrences"])

    def read(path, token):
        return json.loads(machine.succeed(f"curl --silent --fail {bearer(token)} http://127.0.0.1:9095/api/v1/{path}"))

    def status_of(token):
        url = "http://127.0.0.1:9095/api/v1/account"
        return machine.succeed(f"curl --silent --output /dev/null --write-out '%{{http_code}}' {bearer(token)} {url}")

    def fire(name, **labels):
        body = shlex.quote(json.dumps([{"labels": {"alertname": name, **labels}}]))
        machine.succeed(f"curl --silent --fail --json {body} http://127.0.0.1:9093/api/v2/alerts")

    def wait_for_alerts(expected):
        retry(lambda _: alerts() == expected, timeout_seconds=120)

    machine.wait_for_unit(unit)
    machine.wait_for_unit("alertmanager.service")
    machine.wait_for_open_port(9095)
    machine.wait_for_open_port(443)
    machine.wait_for_file(root)

    with subtest("The service runs without a shared token, and an operator adds a user"):
        machine.succeed(${builtins.toJSON (documented "umask 077\ndragoneye-relay-user add")})
        account = read("account", "anna.token")
        assert (account["name"], account["devices"], account["maxDevices"]) == ("anna", 0, 3), account
        assert status_of("/etc/access-token") == "401"
        machine.fail("runuser -u nobody -- dragoneye-relay-user list")

    with subtest("Alertmanager reaches the relay, and the relay is behind Caddy"):
        machine.succeed(f"curl --silent --fail --cacert {root} https://relay.example.org/api/v1/health")
        fire("First")
        wait_for_alerts(["First"])
        assert "lastWebhookAt" in read("status", "anna.token")

    with subtest("The operator limits a user and removes a user, without a restart"):
        pid = machine.succeed(f"systemctl show --property MainPID --value {unit}")
        machine.succeed("dragoneye-relay-user add quetzal --group database >quetzal.token")
        fire("Database", team="db", severity="critical")
        fire("Load", team="db", severity="info")
        wait_for_alerts(["Database", "First", "Load"])
        assert alerts("quetzal.token") == ["Database", "Load"]
        machine.succeed(${
          builtins.toJSON (lib.replaceString "anna" "quetzal" (documented "dragoneye-relay-user limit anna"))
        })
        assert alerts("quetzal.token") == ["Database"]
        assert "quetzal" in machine.succeed("dragoneye-relay-user list")
        machine.succeed("dragoneye-relay-user remove quetzal")
        assert status_of("quetzal.token") == "401"
        assert status_of("anna.token") == "200"
        assert machine.succeed(f"systemctl show --property MainPID --value {unit}") == pid
        machine.succeed("journalctl --sync")
        for secret in ["quetzal", "$(<quetzal.token)", "$(<anna.token)"]:
            machine.fail(f"journalctl --boot --output cat | grep --fixed-strings -- \"{secret}\"")

    with subtest("The service has its own user and hides its secrets"):
        pid = machine.succeed(f"systemctl show --property MainPID --value {unit}").strip()
        assert machine.succeed(f"ps -o user:20= -p {pid}").strip() == "dragoneye-relay"
        value = machine.succeed("cat /etc/dragoneye-relay/webhook-secret").strip()
        machine.fail(f"tr '\\0' '\\n' </proc/{pid}/environ | grep --fixed-strings {value}")
        assert machine.succeed(f"stat --format %a:%U {history}").strip() == "600:dragoneye-relay"
        machine.succeed(f"systemd-analyze security --threshold 25 {unit}")

    with subtest("The backup of the documentation brings the history back"):
        machine.succeed(f'sqlite3 {history} ".backup /root/history.db"')
        fire("Second")
        wait_for_alerts(["Database", "First", "Load", "Second"])
        machine.succeed("systemctl stop alertmanager.service", f"systemctl stop {unit}")
        machine.succeed(${builtins.toJSON (documented "install -m 600 -o dragoneye-relay")})

    with subtest("The secret and the unit of the documentation run the same installation"):
        # The module already made the user, and a new file does not get the permissions of an old one.
        secrets = ${builtins.toJSON (documented "useradd --system")}
        machine.succeed("rm /etc/dragoneye-relay/*", "set -e\n" + secrets.split("\n", 1)[1])
        machine.succeed("mkdir -p /run/systemd/system/manual.service.d")
        machine.copy_from_host("${pkgs.writeText "manual.service" (documented "[Unit]")}", "/run/systemd/system/manual.service")
        machine.copy_from_host(
            "${pkgs.writeText "nixos.conf" ''
              [Service]
              Environment=PATH=${javaPath}
            ''}",
            "/run/systemd/system/manual.service.d/nixos.conf",
        )
        machine.succeed("systemd-analyze verify /run/systemd/system/manual.service")
        machine.succeed("systemctl daemon-reload", "systemctl start manual.service")
        machine.wait_for_open_port(9095, timeout=180)
        assert "Second" not in alerts(), "the restored history must not have the alert after the backup"
        machine.copy_from_host("${pkgs.writeText "users" (documented "#!/bin/sh")}", "/run/users.sh")
        machine.succeed(f"{java} sh /run/users.sh add carol >carol.token")
        assert read("account", "carol.token")["name"] == "carol"

    with subtest("A database from before the users keeps its device, and the shared token still works"):
        machine.succeed("systemctl stop manual.service", f"rm {history}*")
        machine.copy_from_host("${oldDatabase}", "/run/old.sql")
        machine.succeed(f"sqlite3 {history} </run/old.sql && chown dragoneye-relay:dragoneye-relay {history}")
        machine.succeed("/run/current-system/specialisation/shared/bin/switch-to-configuration test")
        machine.wait_for_unit(unit)
        machine.wait_for_open_port(9095)
        assert read("status", "/etc/access-token")["devices"] == 1
        assert read("account", "/etc/access-token")["isShared"]
        assert "1/100" in machine.succeed("dragoneye-relay-user list")
  '';
}
