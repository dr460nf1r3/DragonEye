# shellcheck shell=bash
# Embedded into the `stack-logs` command by nix/stack.nix, which process-compose runs when Loki is ready.
# Gives Loki the known lines. Their age counts from this start, and Loki starts empty, so it has each line one time.
jq '(now | floor) as $now | {streams: map({
	stream,
	values: [.lines[] | ["\($now - .age)000000000", .line, .metadata // {}]]
})}' "$DRAGONEYE_STACK_SRC/loki-lines.json" |
	curl --silent --show-error --fail-with-body --noproxy '*' --json @- http://127.0.0.1:3100/loki/api/v1/push
echo "The known log lines are ready"
