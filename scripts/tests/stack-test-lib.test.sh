#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/redact-lib.sh
source "$scripts/redact-lib.sh"
for name in note print_evidence; do eval "$(function_of stack-run-lib.sh "$name")"; done
# The other parts of the file need the addresses of a stack.
for name in check summary expect_status status api json query_param; do
	eval "$(function_of stack-test-lib.sh "$name")"
done

# suite <command...> runs one good check, and then the command as a check.
suite() {
	export checks=0 failures=0
	check "good" true
	check "tested" "$@"
	summary
}
http() { echo "$*"; }
silent_error() { echo "the cause" >&2 && return 1; }

prints "stack-test: counts the checks" "All 2 checks passed" suite true
refuses "stack-test: a failed check fails the test" "1 of 2 checks failed" suite false
refuses "stack-test: names the failed check" "FAIL  tested" suite false
refuses "stack-test: shows the error of a failed check" "stderr: the cause" suite silent_error
refuses "stack-test: refuses an answer that does not match" "expected: .up" suite json .up echo '{"up": false}'
refuses "stack-test: refuses an answer that is not JSON" "1 of 2" suite json .up echo '<html>'
refuses "stack-test: refuses an empty answer" "1 of 2" suite json .up true
refuses "stack-test: does not ask without a token" "no token" suite api "" https://example.org
prints "stack-test: asks with the token" "Bearer abc https://example.org" api abc https://example.org

printf 'HTTP/2 302 \r\nlocation: /\r\n' >"$work/headers"
passes "stack-test: accepts the expected status" expect_status 302
refuses "stack-test: refuses another status" "expected HTTP 200" suite expect_status 200
prints "stack-test: reads one parameter of a redirect" "a b=" query_param code 'https://example.org/?mycode=x&code=a%20b%3D&state=y'
