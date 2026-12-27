# shellcheck shell=bash
# The log checks of the `stack-test` command. nix/stack.nix embeds this file after stack-test-lib.sh.
# They repeat the lines of dev/stack/loki-lines.json, because the tests of the app depend on them.

# logs <name> <path of Loki> <jq filter> <curl arguments...> does one check for each Grafana role.
# The range is seven days, because a stack that runs for a long time has the lines of its start.
logs() {
	local name=$1 path=$2 filter=$3 user
	shift 3
	for user in dragon editor viewer; do
		check "loki: $name, for $user" answers 200 "$filter" "$(token "$user" access_token)" --get \
			--data "start=$(($(date +%s) - 7 * 86400))" "$@" "$LOKI_PROXY/loki/api/v1/$path"
	done
}

# log_lines <name> <LogQL query> <jq filter> gives the filter a list of {stream, time, line}, the oldest first.
log_lines() {
	logs "$1" query_range "[.data.result[] | .stream as \$stream | .values[] | {stream: \$stream, time: .[0], line: .[1]}]
		| sort_by(.time, .line) | $3" --data-urlencode "query=$2"
}

# refused_query <token> <LogQL query> expects the message of the parser, which is not JSON.
refused_query() {
	local answer
	answer=$(api "$1" --get --data-urlencode "query=$2" "$LOKI_PROXY/loki/api/v1/query_range") || return
	expect_status 400 || return
	[[ $answer == *"parse error"* ]] || {
		note "expected the message of the parser"
		return 1
	}
}

# logs_checks <base URL of the data source proxy>
logs_checks() {
	local LOKI_PROXY=$1/loki user
	endpoint GET "$GRAFANA_URL" /api/datasources/uid/loki 200 '.type == "loki" and .access == "proxy"'

	logs "the streams have the labels job, instance and level" labels '["instance", "job", "level"] - .data == []'
	# The target and the alert TargetDown have the same job and instance.
	logs "the label job has its values" label/job/values '.data == ["missing", "node"]'
	logs "the label instance has its values" label/instance/values '.data == ["127.0.0.1:9100", "127.0.0.1:9199"]'
	logs "the label level has its values" label/level/values '.data == ["error", "info", "warn"]'
	logs "the job missing has one stream without the label level" series \
		'.data | length == 1 and (.[0] | has("level") | not)' --data-urlencode 'match[]={job="missing"}'

	# The numbers also prove that a second start does not add the lines again.
	log_lines "the job node has five lines in three levels" '{job="node"}' \
		'map(.stream.level) == ["info", "info", "warn", "info", "error"]'
	log_lines "the job missing has four lines" '{job="missing"}' 'length == 4'
	log_lines "a line filter finds the refused connection" '{job="missing"} |= "connection refused"' \
		'map(.line) == ["level=error msg=\"connection refused\" attempt=3"]'
	log_lines "two lines of one stream have the same time" '{job="missing"} |= "retry"' \
		'map(.line) == ["level=warn msg=\"retry\" attempt=1", "level=warn msg=\"retry\" attempt=2"] and .[0].time == .[1].time'
	log_lines "the JSON parser reads a line" '{job="node"} | json | msg="disk almost full"' \
		'length == 1 and .[0].stream.device == "/dev/vda1"'
	log_lines "the logfmt parser reads a line" '{job="missing"} | logfmt | level="error"' \
		'length == 1 and .[0].stream.attempt == "3"'
	log_lines "the structured metadata joins two jobs" '{job=~".+"} | request_id="req-0002"' \
		'map(.stream.job) == ["node", "missing"]'

	# Without this header, Loki mixes the structured metadata with the labels of the stream.
	logs "the header separates the structured metadata from the labels" query_range \
		'.data.result | length == 1 and .[0].stream == {job: "missing", instance: "127.0.0.1:9199", service_name: "missing"}
			and .[0].values[0][2].structuredMetadata.request_id == "req-0002"' \
		--header 'X-Loki-Response-Encoding-Flags: categorize-labels' \
		--data-urlencode 'query={job="missing"} |= "connection refused"'
	endpoint POST "$LOKI_PROXY" /loki/api/v1/query_range 403 '.message | test("not allowed")' \
		--data-urlencode 'query={job="missing"}'

	for user in dragon editor viewer; do
		check "loki: a LogQL error gives 400 and its message to $user" \
			refused_query "$(token "$user" access_token)" '{job='
	done
}
