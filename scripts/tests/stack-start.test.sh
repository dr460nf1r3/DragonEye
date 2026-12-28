#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/redact-lib.sh
source "$scripts/redact-lib.sh"
# stack-run-lib.sh sets an exit trap that stops the stack, so the test takes only these functions from it.
for name in note retry has_metrics processes_ready ended_processes stack_ready print_evidence; do
	eval "$(function_of stack-run-lib.sh "$name")"
done
eval "$(grep '^readonly START_LIMIT=' "$scripts/stack-run-lib.sh")"

secret=$(printf '0123456789abcdef%.0s' {1..4})
# A stack in which node-exporter was ready and then ended, as on a runner of the pipeline.
process-compose() {
	case "$*" in
	*"list --output json"*)
		cat <<-JSON
			[{"name":"grafana","is_ready":"Ready","status":"Running","exit_code":0},
			 {"name":"loki-lines","is_ready":"-","status":"Completed","exit_code":0},
			 {"name":"node-exporter","is_ready":"Ready","status":"Completed","exit_code":-1}]
		JSON
		;;
	*"project is-ready"*) return 1 ;;
	*"process logs node-exporter"*)
		printf 'level=INFO msg="a collector that is on" number=%s\n' {1..5}
		echo "panic: bind 127.0.0.1:9100 with $secret"
		;;
	*"process logs"*) echo "the log of another process" ;;
	esac
}
sleep() { :; }

start() {
	stack_ready || {
		echo "after ${SECONDS}s"
		print_evidence
		return 1
	}
}

refuses "stack: a process that ended stops the wait" "node-exporter: Completed, exit code -1" start
# The old wait ended at the limit. A second can pass on a slow machine.
grep --quiet --line-regexp --extended-regexp "after [0-5]s" "$work/output" || failed "stack: stops at once" "it waited"
refuses "stack: prints the log of the process that ended" "panic: bind 127.0.0.1:9100 with <redacted>" start
if grep --quiet --fixed-strings "the log of another process" "$work/output"; then
	failed "stack: prints only the log of the process that ended" "it has the log of another process"
fi
echo "ok    stack: prints only the log of the process that ended"

# node_exporter collects all metrics for each request of /metrics. On a busy runner that takes longer than the
# time of a probe, and process-compose then ends the process although it works.
light_probes() {
	! grep --line-number 'ready [0-9]* "/metrics"' "$scripts/../nix/stack.nix"
}
passes "stack: no probe asks for a page that collects metrics" light_probes
slow_probes() {
	grep --quiet 'timeout_seconds = [5-9];' "$scripts/../nix/stack.nix"
}
passes "stack: a probe waits longer than a second for a busy runner" slow_probes
