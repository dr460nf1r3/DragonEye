# One command starts Authelia, Caddy, Grafana, Prometheus, Alertmanager, Loki, node_exporter, ntfy
# and the relay.
{ pkgs, src }:
let
  inherit (pkgs) lib;
  inherit (import ./java.nix { inherit pkgs; }) jdk gradle;

  probeTiming = {
    initial_delay_seconds = 1;
    period_seconds = 1;
    # The default of one second is too short for a runner that also builds or starts the emulator.
    timeout_seconds = 5;
    failure_threshold = 60;
  };
  ready =
    port: path:
    probeTiming
    // {
      http_get = {
        host = "127.0.0.1";
        inherit port path;
      };
    };
  # process-compose reads a backslash before a newline as the letter n, so each command must be one line.
  oneLine = lib.concatStringsSep " ";

  # Grafana downloads its data source plugins at startup, which needs a network and has no fixed version.
  grafanaPlugins = pkgs.linkFarm "grafana-plugins" { inherit (pkgs.grafanaPlugins) loki prometheus; };

  processCompose = (pkgs.formats.yaml { }).generate "process-compose.yaml" {
    version = "0.5";
    processes = {
      authelia = {
        command = "authelia --config ${src}/authelia.yml --config.experimental.filters template";
        readiness_probe = ready 9091 "/api/health";
      };
      prometheus = {
        command = oneLine [
          ''prometheus --config.file=${src}/prometheus.yml --storage.tsdb.path="$DRAGONEYE_STATE/prometheus"''
          "--web.listen-address=127.0.0.1:9090 --web.enable-lifecycle"
          ''--web.external-url="https://prometheus.$DRAGONEYE_DOMAIN:8443"''
        ];
        readiness_probe = ready 9090 "/-/ready";
      };
      alertmanager = {
        command = oneLine [
          ''alertmanager --config.file="$DRAGONEYE_STATE/alertmanager/alertmanager.yml" --storage.path="$DRAGONEYE_STATE/alertmanager"''
          "--web.listen-address=127.0.0.1:9093 --cluster.listen-address="
          ''--web.external-url="https://alertmanager.$DRAGONEYE_DOMAIN:8443"''
        ];
        readiness_probe = ready 9093 "/-/ready";
      };
      loki = {
        # The known lines are new at each start, so the ones of an earlier start must not stay.
        command = oneLine [
          ''rm -rf -- "$DRAGONEYE_STATE/loki" &&''
          "exec loki -config.file=${src}/loki.yml -config.expand-env=true"
        ];
        readiness_probe = ready 3100 "/ready";
      };
      loki-lines = {
        command = lib.getExe stack-logs;
        depends_on.loki.condition = "process_healthy";
      };
      relay = {
        command = lib.getExe stack-relay;
        # Caddy makes the certificate authority that the relay must trust.
        depends_on.caddy.condition = "process_healthy";
        readiness_probe = ready 9095 "/api/v1/health";
      };
      # The push server of UnifiedPush.
      ntfy = {
        command = oneLine [
          "ntfy serve --listen-http 127.0.0.1:2586 --behind-proxy --visitor-request-limit-exempt-hosts 127.0.0.1"
          ''--base-url "https://ntfy.$DRAGONEYE_DOMAIN:8443" --cache-file "$DRAGONEYE_STATE/ntfy/cache.db"''
        ];
        readiness_probe = ready 2586 "/v1/health";
      };
      node-exporter = {
        command = "node_exporter --web.listen-address=127.0.0.1:9100";
        # Not /metrics, which collects everything for each request. process-compose ends a process whose
        # probe fails too often, and that page is too slow on a busy runner.
        readiness_probe = ready 9100 "/";
      };
      grafana = {
        command = oneLine [
          "grafana server --homepath ${pkgs.grafana}/share/grafana --config ${src}/grafana.ini"
          ''cfg:paths.data="$DRAGONEYE_STATE/grafana" cfg:paths.logs="$DRAGONEYE_STATE/grafana/log"''
          "cfg:paths.plugins=${grafanaPlugins}"
          "cfg:paths.provisioning=${src}/grafana/provisioning"
          ''cfg:auth.jwt.key_file="$DRAGONEYE_STATE/authelia/oidc.pub"''
          ''cfg:server.root_url="https://grafana.$DRAGONEYE_DOMAIN:8443/"''
        ];
        readiness_probe = ready 3000 "/api/health";
      };
      grafana-accounts = {
        command = lib.getExe stack-accounts;
        depends_on.grafana.condition = "process_healthy";
      };
      caddy = {
        command = "caddy run --config ${src}/Caddyfile --adapter caddyfile";
        # A process without a probe counts as ready while it runs, so the stack waits for the accounts and
        # the log lines here.
        depends_on.grafana-accounts.condition = "process_completed_successfully";
        depends_on.loki-lines.condition = "process_completed_successfully";
        readiness_probe = probeTiming // {
          exec.command = oneLine [
            "curl --silent --fail --noproxy '*' --output /dev/null --connect-to ::127.0.0.1:8443"
            ''--cacert "$DRAGONEYE_STATE/caddy/pki/authorities/local/root.crt"''
            ''"https://auth.$DRAGONEYE_DOMAIN:8443/api/health"''
          ];
        };
      };
    };
  };

  # Grafana creates a user and a token only through its API, so this runs after Grafana starts.
  stack-accounts = pkgs.writeShellApplication {
    name = "stack-accounts";
    runtimeInputs = [
      pkgs.coreutils
      pkgs.curl
      pkgs.jq
    ];
    text = builtins.readFile ../scripts/stack-accounts.sh;
  };

  stack-logs = pkgs.writeShellApplication {
    name = "stack-logs";
    runtimeInputs = [
      pkgs.curl
      pkgs.jq
    ];
    text = builtins.readFile ../scripts/stack-logs.sh;
  };

  stack-relay = pkgs.writeShellApplication {
    name = "stack-relay";
    runtimeInputs = [ jdk ];
    text = builtins.readFile ../scripts/stack-relay.sh;
  };

  runtimeInputs = [
    pkgs.authelia
    pkgs.caddy
    pkgs.coreutils
    pkgs.curl
    pkgs.git
    pkgs.grafana
    pkgs.grafana-loki
    gradle
    pkgs.jq
    pkgs.ntfy-sh
    pkgs.openssl
    pkgs.process-compose
    pkgs.prometheus
    pkgs.prometheus-alertmanager
    pkgs.prometheus-node-exporter
  ];

  env = ''
    built_relay=relay/build/install/dragoneye-relay
    root=$(git rev-parse --show-toplevel 2>/dev/null || pwd)
    export DRAGONEYE_STATE=''${DRAGONEYE_STATE:-$root/.dev/stack}
    export DRAGONEYE_DOMAIN=''${DRAGONEYE_DOMAIN:-127.0.0.1.sslip.io}
    export DRAGONEYE_STACK_SRC=${src}
    export DRAGONEYE_RELAY=''${DRAGONEYE_RELAY:-$root/$built_relay}
    export PC_SOCKET_PATH=$DRAGONEYE_STATE/process-compose.sock
  '';

  stack = pkgs.writeShellApplication {
    name = "stack";
    inherit runtimeInputs;
    text = ''
      ${env}
      export JAVA_HOME=${jdk.home}
      ${builtins.readFile ../scripts/stack-setup.sh}
      case "''${1:-up}" in
      up)
        build_relay
        exec process-compose --use-uds -f ${processCompose} up --keep-project "''${@:2}"
        ;;
      down) exec process-compose --use-uds down ;;
      info) stack_info ;;
      *)
        echo "usage: stack [up [process-compose options] | down | info]" >&2
        exit 2
        ;;
      esac
    '';
  };

  # A command that starts the stack itself. The scripts are joined, so an earlier one is a library for the next.
  stackCommand =
    name: scripts:
    pkgs.writeShellApplication {
      inherit name;
      runtimeInputs = runtimeInputs ++ [ stack ];
      text = lib.concatStringsSep "\n" (
        [ env ] ++ map builtins.readFile ([ ../scripts/redact-lib.sh ] ++ scripts)
      );
    };

  stack-test = stackCommand "stack-test" [
    ../scripts/stack-run-lib.sh
    ../scripts/stack-test-lib.sh
    ../scripts/stack-test-push.sh
    ../scripts/stack-test-logs.sh
    ../scripts/stack-test-outage.sh
    ../scripts/stack-test-variables.sh
    ../scripts/stack-test-panels.sh
    ../scripts/stack-test-annotations.sh
    ../scripts/stack-test.sh
  ];

  with-stack = stackCommand "with-stack" [
    ../scripts/stack-run-lib.sh
    ../scripts/with-stack.sh
  ];
in
{
  inherit stack stack-test with-stack;
}
