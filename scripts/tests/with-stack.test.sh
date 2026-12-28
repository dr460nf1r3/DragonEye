#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# nix/stack.nix joins the same files in the same order.
{
	echo "#!$BASH"
	echo 'set -euo pipefail'
	cat "$scripts/redact-lib.sh" "$scripts/stack-run-lib.sh" "$scripts/with-stack.sh"
} >"$work/with-stack"
mkdir "$work/bin"
cat >"$work/bin/stack" <<'SH2'
#!/bin/sh
echo "stack $*" >>"$CALLS"
[ "$1" != up ] || [ "$STACK_STATUS" = 0 ] || echo "the port 8443 is in use"
exit "$STACK_STATUS"
SH2
cat >"$work/bin/process-compose" <<'SH2'
#!/bin/sh
case $* in
*"project state") exit "$NOT_RUNNING" ;;
*"project is-ready") [ "$GRAFANA" = Running ] ;;
*"list --output json") echo "[{\"name\":\"grafana\",\"is_ready\":\"Ready\",\"status\":\"$GRAFANA\",\"exit_code\":1}]" ;;
*"process logs"*) echo "grafana cannot open its database" ;;
esac
SH2
# Prometheus with its metrics.
printf '#!/bin/sh\necho %s\n' "'{\"data\":{\"result\":[1]}}'" >"$work/bin/curl"
cat >"$work/bin/tested" <<'SH2'
#!/bin/sh
echo "command $*" >>"$CALLS"
exit "$COMMAND_STATUS"
SH2
chmod +x "$work"/bin/* "$work/with-stack"
export PATH=$work/bin:$PATH CALLS=$work/calls NOT_RUNNING=1 GRAFANA=Running STACK_STATUS=0 COMMAND_STATUS=0

run() {
	rm -f "$CALLS"
	"$work/with-stack" "$@"
}
has_status() {
	local status=0
	run tested || status=$?
	[ "$status" = "$1" ]
}
called() { diff <(printf '%s\n' "$@") "$CALLS"; }
up='stack up -t=false --detached'

refuses "with-stack: needs a command" "usage: with-stack" run
passes "with-stack: starts nothing without a command" test ! -e "$CALLS"
passes "with-stack: runs a command" run tested one "two three"
passes "with-stack: starts the stack before the command and stops it after" called "$up" "command one two three" "stack down"
COMMAND_STATUS=7 passes "with-stack: ends with the status of the command" has_status 7
passes "with-stack: stops the stack after a failed command" called "$up" "command " "stack down"

NOT_RUNNING=0 passes "with-stack: uses a stack that runs" run tested
passes "with-stack: does not stop a stack that it did not start" called "command "

STACK_STATUS=1 refuses "with-stack: shows why the stack did not start" "the port 8443 is in use" run tested
passes "with-stack: runs no command without a stack" called "$up" "stack down"
GRAFANA=Completed refuses "with-stack: shows the process that ended" "grafana cannot open its database" run tested
passes "with-stack: runs no command with a broken stack" called "$up" "stack down"
