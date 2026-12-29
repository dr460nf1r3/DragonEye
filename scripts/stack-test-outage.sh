# shellcheck shell=bash
# The checks of the `stack-test` command that stop real processes of the stack. nix/stack.nix embeds this file.

# through_outage <process> <command...> runs the command while the process is stopped, and starts the process again.
through_outage() {
	local process=$1 status=0
	shift
	process-compose --use-uds process stop "$process" || return
	retry "$@" || status=1
	# The stop returns before the process has ended, and process-compose starts no process that still runs.
	retry process-compose --use-uds process start "$process" || return
	SECONDS=0
	processes_ready || return
	return "$status"
}

# is_outage <token> <curl arguments...> is true for the status codes that make the app show its kept data.
is_outage() {
	api "$@"
	[[ $(status) =~ ^50[234]$ ]] || {
		note "expected HTTP 502, 503 or 504"
		return 1
	}
}

# Grafana answers, but the result of the query has the status of the outage.
query_is_outage() {
	json '.results.A | (.status == 502 or .status == 504) and (.error | length > 0)' \
		api "$1" --json "${query:?}" \
		"$GRAFANA_URL/api/ds/query"
}

# outage_checks <token> stops each server that the app reads. A stack that somebody uses keeps its processes.
outage_checks() {
	local token=$1
	if ! "${started:?}"; then
		echo "      The stack was not started by this test, so no process is stopped"
		return
	fi
	check "outage: the alerts give a gateway error without Alertmanager" \
		through_outage alertmanager is_outage "$token" "$GRAFANA_URL/api/datasources/proxy/uid/alertmanager/api/v2/alerts"
	check "outage: Alertmanager answers again" \
		retry json 'type == "array"' api "$token" "$GRAFANA_URL/api/datasources/proxy/uid/alertmanager/api/v2/alerts"
	check "outage: a panel query gives a gateway error in its result without Prometheus" \
		through_outage prometheus query_is_outage "$token"
	check "outage: a panel query gives frames again" \
		retry json '.results.A.frames | length > 0' api "$token" --json "$query" "$GRAFANA_URL/api/ds/query"
	check "outage: Caddy gives a gateway error without Grafana" \
		through_outage grafana is_outage "$token" "$GRAFANA_URL/api/search?type=dash-db"
	check "outage: Grafana gives the dashboards again" \
		retry json 'any(.[]; .uid == "dragoneye-node")' api "$token" "$GRAFANA_URL/api/search?type=dash-db"
}
