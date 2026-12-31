# Runs the container image in a virtual machine with the files and the commands of the user documentation.
{
  pkgs,
  version,
  image,
}:
let
  inherit (pkgs) lib;

  page = import ./documented.nix {
    inherit lib;
    page = ../docs/src/content/docs/relay.md;
  };
  documented = start: lib.replaceString "<version>" version (page start);
  command = start: builtins.toJSON "set -e\n${documented start}";

  override = pkgs.writeText "compose.override.yaml" (
    documented "services:\n  relay:\n    environment:"
    + "\n    extra_hosts: ['push.example.org:host-gateway']\n"
  );
in
pkgs.testers.runNixOSTest {
  name = "relay-image";
  requiredFeatures.kvm = false;

  nodes.machine = {
    virtualisation = {
      docker.enable = true;
      diskSize = 4096;
      memorySize = 1536;
    };
    networking = {
      firewall.enable = false;
      hosts."127.0.0.1" = [ "push.example.org" ];
    };
    # A push server with a certificate of its own authority.
    services.caddy = {
      enable = true;
      virtualHosts."push.example.org" = {
        logFormat = "output stdout";
        extraConfig = ''
          tls internal
          respond 201
        '';
      };
    };
    environment.systemPackages = [
      pkgs.jq
      pkgs.openssl
    ];
  };

  testScript = ''
    import json
    import shlex

    folder = "/srv/relay"
    root = "/var/lib/caddy/.local/share/caddy/pki/authorities/local/root.crt"
    url = "http://127.0.0.1:9095/api/v1"

    def run(command):
        return machine.succeed(f"cd {folder}\n{command}")

    def send(path, content, secret, method="POST"):
        body = shlex.quote(json.dumps(content))
        header = f"\"Authorization: Bearer $(<{secret})\""
        return run(f"curl --silent --show-error --fail --request {method} --header {header} --json {body} {url}{path}")

    def fire(name):
        alert = {
            "status": "firing",
            "labels": {"alertname": name},
            "annotations": {},
            "startsAt": machine.succeed("date --utc +%Y-%m-%dT%H:%M:%SZ").strip(),
            "endsAt": "0001-01-01T00:00:00Z",
            "generatorURL": "",
            "fingerprint": name.lower().encode().hex().rjust(16, "0"),
        }
        send("/webhook/alertmanager", {
            "version": "4", "groupKey": name, "status": "firing", "receiver": "relay", "groupLabels": {},
            "commonLabels": {}, "commonAnnotations": {}, "externalURL": "", "alerts": [alert],
        }, "webhook-secret")

    def alerts():
        limits = run("jq --null-input '{range: {start: (now - 3600 | todate), end: (now + 60 | todate)}}'")
        answer = send("/history/query", json.loads(limits), "anna.token")
        return sorted(entry["labels"]["alertname"] for entry in json.loads(answer)["occurrences"])

    def wait_for_relay():
        machine.wait_until_succeeds(f"curl --silent --fail {url}/health", timeout=120)

    machine.wait_for_unit("docker.service")
    machine.wait_for_file(root)
    machine.succeed(f"mkdir {folder}", "docker load --input ${image}")
    machine.copy_from_host("${pkgs.writeText "compose.yaml" (documented "services:\n  relay:\n    image:")}", f"{folder}/compose.yaml")

    with subtest("The image has only what the relay needs"):
        size = int(machine.succeed("stat --dereference --format %s ${image}"))
        assert size < 50_000_000, f"the image has {size} bytes, so a whole package is probably in it"
        machine.fail("docker run --rm --entrypoint sh ghcr.io/dr460nf1r3/dragoneye-relay:${version} -c true")

    with subtest("The files of the documentation start the relay without any right"):
        run(${command "umask 077\nopenssl rand -hex 32 >webhook-secret\n"})
        run(${command "docker compose up --detach"})
        wait_for_relay()
        pid = run("docker inspect --format '{{.State.Pid}}' $(docker compose ps --quiet relay)").strip()
        status = dict(line.split(":\t", 1) for line in machine.succeed(f"cat /proc/{pid}/status").splitlines())
        assert status["Uid"].split() == ["65532"] * 4, status["Uid"]
        assert int(status["CapBnd"], 16) == int(status["CapEff"], 16) == 0, status
        assert status["NoNewPrivs"] == "1"

    with subtest("An operator adds a user, and the relay stores an alert"):
        run(${command "umask 077\ndocker compose exec -T relay"})
        assert "anna" in run("docker compose exec -T relay java @/relay user list")
        fire("First")
        assert alerts() == ["First"]

    with subtest("The backup of the documentation brings the history back"):
        run(${command "docker compose stop relay\n"})
        wait_for_relay()
        fire("Second")
        assert alerts() == ["First", "Second"]
        run(${command "docker compose down --volumes"})
        wait_for_relay()
        assert alerts() == ["First"]

    with subtest("The relay encrypts a push message and trusts the authority of the push server"):
        run(f"cp {root} ca.crt")
        run(${command "docker compose cp relay:/java"})
        machine.copy_from_host("${override}", f"{folder}/compose.override.yaml")
        run("docker compose up --detach")
        wait_for_relay()
        send("/../v2/devices/8d8ac610-566d-4ef0-9c22-186b2a5ed793", {
            "endpoint": {
                "type": "unifiedpush",
                "url": "https://push.example.org/phone",
                # The keys of the example in RFC 8291.
                "publicKey": "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4",
                "auth": "BTBZMqHH6r4Tts7J_aSIgg",
            },
        }, "anna.token", "PUT")
        fire("Third")
        machine.wait_until_succeeds("journalctl --unit caddy --output cat | grep '\"uri\":\"/phone\".*\"status\":201'", timeout=60)
  '';
}
