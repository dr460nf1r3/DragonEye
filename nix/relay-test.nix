# Runs the relay in a virtual machine: as the NixOS service, and as the unit of the user documentation.
{ pkgs, relayModule }:
let
  inherit (pkgs) lib;

  # The block of the page that starts with this text, so the test fails when the page has an error.
  documented =
    start:
    let
      blocks = lib.filter lib.isString (
        builtins.split "\n```[a-z]*\n" (builtins.readFile ../docs/src/relay.md)
      );
      matches = lib.filter (lib.hasPrefix start) blocks;
    in
    assert lib.assertMsg (
      lib.length matches == 1
    ) "docs/src/relay.md must have one block with ${start}";
    lib.head matches;

  module = builtins.readFile ./relay-module.nix;
  missing = lib.filter (variable: !lib.hasInfix "${variable} =" module) (
    lib.unique (
      lib.concatLists (
        lib.filter lib.isList (
          builtins.split "(DRAGONEYE_RELAY_[A-Z_]+)" (builtins.readFile ../docs/src/relay.md)
        )
      )
    )
  );
in
assert lib.assertMsg (
  missing == [ ]
) "nix/relay-module.nix needs an option for ${toString missing}, which docs/src/relay.md describes";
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
        printf 'access%.0s' {1..6} >/etc/dragoneye-relay/access-token)
      '';

      services.dragoneye-relay = {
        enable = true;
        alertmanagerUrl = "http://127.0.0.1:9093";
        webhookSecretFile = "/etc/dragoneye-relay/webhook-secret";
        accessTokenFile = "/etc/dragoneye-relay/access-token";
      };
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
    root = "/var/lib/caddy/.local/share/caddy/pki/authorities/local/root.crt"

    def alerts():
        query = """'{range: {start: (now - 3600 | todate), end: (now + 60 | todate)}}'"""
        answer = machine.succeed(
            f"curl --silent --show-error --fail --cacert {root}"
            " --header @<(printf 'Authorization: Bearer %s' \"$(</etc/dragoneye-relay/access-token)\")"
            f' --json "$(jq -n {query})" https://relay.example.org/api/v1/history/query'
        )
        return sorted(entry["labels"]["alertname"] for entry in json.loads(answer)["occurrences"])

    def fire(name):
        body = shlex.quote(json.dumps([{"labels": {"alertname": name}}]))
        machine.succeed(f"curl --silent --fail --json {body} http://127.0.0.1:9093/api/v2/alerts")

    def wait_for_alerts(expected):
        retry(lambda _: alerts() == expected, timeout_seconds=120)

    machine.wait_for_unit(unit)
    machine.wait_for_unit("alertmanager.service")
    machine.wait_for_open_port(9095)
    machine.wait_for_open_port(443)
    machine.wait_for_file(root)

    with subtest("Alertmanager reaches the relay, and the relay is behind Caddy"):
        machine.succeed(f"curl --silent --fail --cacert {root} https://relay.example.org/api/v1/health")
        fire("First")
        wait_for_alerts(["First"])
        status = "curl --silent --header @<(printf 'Authorization: Bearer %s' \"$(</etc/dragoneye-relay/access-token)\")"
        assert "lastWebhookAt" in machine.succeed(f"{status} http://127.0.0.1:9095/api/v1/status")

    with subtest("The service has its own user and hides its secrets"):
        pid = machine.succeed(f"systemctl show --property MainPID --value {unit}").strip()
        assert machine.succeed(f"ps -o user:20= -p {pid}").strip() == "dragoneye-relay"
        for secret in ["webhook-secret", "access-token"]:
            value = machine.succeed(f"cat /etc/dragoneye-relay/{secret}").strip()
            machine.fail(f"tr '\\0' '\\n' </proc/{pid}/environ | grep --fixed-strings {value}")
        assert machine.succeed(f"stat --format %a:%U {history}").strip() == "600:dragoneye-relay"
        machine.succeed(f"systemd-analyze security --threshold 25 {unit}")

    with subtest("The backup of the documentation brings the history back"):
        machine.succeed(f'sqlite3 {history} ".backup /root/history.db"')
        fire("Second")
        wait_for_alerts(["First", "Second"])
        machine.succeed("systemctl stop alertmanager.service", f"systemctl stop {unit}")
        machine.succeed(${builtins.toJSON (documented "install -m 600 -o dragoneye-relay")})

    with subtest("The secrets and the unit of the documentation run the same installation"):
        # The module already made the user, and a new file does not get the permissions of an old one.
        secrets = ${builtins.toJSON (documented "useradd --system")}
        machine.succeed("rm /etc/dragoneye-relay/*", "set -e\n" + secrets.split("\n", 1)[1])
        machine.succeed("mkdir -p /run/systemd/system/manual.service.d")
        machine.copy_from_host("${pkgs.writeText "manual.service" (documented "[Unit]")}", "/run/systemd/system/manual.service")
        machine.copy_from_host(
            "${pkgs.writeText "nixos.conf" ''
              [Service]
              Environment=PATH=${
                lib.makeBinPath [
                  pkgs.coreutils
                  pkgs.findutils
                  pkgs.gnused
                  pkgs.jdk21_headless
                ]
              }
            ''}",
            "/run/systemd/system/manual.service.d/nixos.conf",
        )
        machine.succeed("systemd-analyze verify /run/systemd/system/manual.service")
        machine.succeed("systemctl daemon-reload", "systemctl start manual.service")
        machine.wait_for_open_port(9095, timeout=180)
        assert alerts() == ["First"], "the restored history must not have the alert after the backup"
  '';
}
