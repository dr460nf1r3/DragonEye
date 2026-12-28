#!/usr/bin/env bash
# Runs all tests of the scripts at the same time, or only the given ones.
set -euo pipefail
cd "$(dirname "$0")"

(($# > 0)) || set -- *.test.sh
logs=$(mktemp -d)
trap 'rm -rf -- "${logs:?}"' EXIT

declare -A pids
for test in "$@"; do
	timeout 600 bash "$test" >"$logs/$test" 2>&1 &
	pids[$test]=$!
done

status=0
for test in "$@"; do
	code=0
	wait "${pids[$test]}" || code=$?
	echo "== $test"
	cat "$logs/$test"
	((code != 124)) || echo "FAIL  $test: it did not end within 10 minutes"
	((code == 0)) || status=1
done
exit "$status"
