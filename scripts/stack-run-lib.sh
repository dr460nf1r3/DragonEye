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

redact() {
	sed -E -e 's/authelia_(at|rt|ac)_[A-Za-z0-9_.~-]+/<redacted>/g' -e 's/eyJ[A-Za-z0-9_.-]+/<redacted>/g' \
		-e 's/((request_uri|consent_id|flow_id|state|nonce|code_challenge)(=|%3D))[^&" ]+/\1<redacted>/g'
}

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

# print_evidence prints the last lines that a failed command noted.
print_evidence() {
	tail --lines=4 "$work/evidence" | sed 's/^/      /'
}

stack_ready() {
	# process-compose writes debug lines to stderr, which would hide the evidence.
	retry process-compose --use-uds project is-ready 2>/dev/null && return
	note "$(process-compose --use-uds list --output json 2>/dev/null |
		jq --raw-output '.[] | select(.is_ready != "Ready") | "\(.name): \(.status), exit code \(.exit_code)"')"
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
