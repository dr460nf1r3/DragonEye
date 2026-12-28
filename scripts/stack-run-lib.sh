# shellcheck shell=bash
# Starts and stops the test stack for the commands `stack-test` and `with-stack`. nix/stack.nix embeds this file.
work=$(mktemp -d)
started=false

cleanup() {
	local status=$?
	if $started; then
		stack down >/dev/null 2>&1 || echo "could not stop the stack" >&2
	fi
	rm -rf -- "${work:?}"
	exit "$status"
}
trap cleanup EXIT
trap 'exit 130' INT TERM

# note <text> records one line of evidence. A failing check prints the last lines.
note() {
	local line
	line=$(printf %s "$*" | tr -s '[:space:]' ' ' | redact)
	printf '%s\n' "${line:0:400}" >>"$work/evidence"
}

# Status 2 of the command means that a new attempt cannot help.
retry() {
	local _ status
	for _ in {1..60}; do
		status=0
		"$@" || status=$?
		((status == 0)) && return
		((status == 2)) && return 1
		sleep 1
	done
	return 1
}

# print_start prints how long each process needed, to find the cause of a slow start.
print_start() {
	[[ ! -s $work/start ]] || sed 's/^/      /' "$work/start"
}

# print_evidence prints the last lines that a failed command noted.
print_evidence() {
	tail --lines=4 "$work/evidence" | sed 's/^/      /'
}

# Prometheus answers before its first scrape. A rate needs two samples, and the last point of a chart is up to one step of
# 15 seconds old, because Prometheus and Grafana align the points to the step.
has_metrics() {
	curl --silent --fail --noproxy '*' --get http://127.0.0.1:9090/api/v1/query \
		--data-urlencode 'query=count_over_time(node_uname_info[15s] offset 15s) >= 2' |
		jq --exit-status '.data.result | length > 0' >/dev/null
}

# A runner of the pipeline needs more time than a development machine, so the limit is a time and not a count.
readonly START_LIMIT=300

# processes_ready waits for all processes and records the second in which each one was ready first.
processes_ready() {
	local name
	while ((SECONDS < START_LIMIT)); do
		# process-compose writes debug lines to stderr, which would hide the evidence.
		while read -r name; do
			grep --quiet --line-regexp --fixed-strings "$name" "$work/ready" 2>/dev/null && continue
			echo "$name" >>"$work/ready"
			ready_after+="$name ${SECONDS}s, "
		done < <(process-compose --use-uds list --output json 2>/dev/null |
			jq --raw-output '.[] | select(.is_ready == "Ready") | .name')
		process-compose --use-uds project is-ready >/dev/null 2>&1 && return
		# No process of the stack starts again, so the stack cannot become ready after one of them failed.
		[[ -z $(ended_processes) ]] || return 1
		sleep 1
	done
	return 1
}

# ended_processes prints each process that ended with a failure.
ended_processes() {
	process-compose --use-uds list --output json 2>/dev/null |
		jq --raw-output '.[] | select(.status == "Completed" and .exit_code != 0) | .name'
}

stack_ready() {
	local ready_after=""
	SECONDS=0
	if processes_ready; then
		echo "ready after: ${ready_after%, }" >"$work/start"
		retry has_metrics && echo "metrics after: ${SECONDS}s" >>"$work/start" && return
		note "Prometheus has no metrics of node_exporter"
		return 1
	fi
	local name
	note "ready after: ${ready_after%, }"
	note "$(process-compose --use-uds list --output json 2>/dev/null | jq --raw-output '.[] |
		select(.is_ready != "Ready" or (.status == "Completed" and .exit_code != 0)) |
		"\(.name): \(.status), exit code \(.exit_code)"')"
	for name in $(ended_processes); do
		# The cause is at the end of the log, and a note keeps only its start. A cut could leave a part of a secret,
		# so the redaction comes first.
		note "$name: $(process-compose --use-uds process logs "$name" --tail 5 2>/dev/null | redact | tail --bytes=300)"
	done
	return 1
}

# start_stack uses a running stack or starts one that the exit trap stops.
start_stack() {
	if process-compose --use-uds project state >/dev/null 2>&1; then
		echo "The stack is running. The test uses it and does not stop it."
		return
	fi
	echo "Starting the stack"
	started=true
	stack up -t=false --detached >"$work/stack.log" 2>&1 || {
		tail --lines=20 "$work/stack.log" >&2
		return 1
	}
}
