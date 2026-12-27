# shellcheck shell=bash
# Embedded into the `with-stack` command by nix/stack.nix. Runs a command while the test stack runs.
(($# > 0)) || {
	echo "usage: with-stack <command> [arguments]" >&2
	exit 2
}

start_stack
stack_ready || {
	echo "The stack is not ready" >&2
	print_evidence >&2
	exit 1
}
"$@"
