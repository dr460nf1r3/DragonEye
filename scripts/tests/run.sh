#!/usr/bin/env bash
# Runs all tests of the scripts at the same time, or only the given ones.
set -euo pipefail
cd "$(dirname "$0")"

(($# > 0)) || set -- *.test.sh
logs=$(mktemp -d)
trap 'rm -rf -- "${logs:?}"' EXIT

declare -A pids
for test in "$@"; do
	bash "$test" >"$logs/$test" 2>&1 &
	pids[$test]=$!
done

status=0
for test in "$@"; do
	wait "${pids[$test]}" || status=1
	echo "== $test"
	cat "$logs/$test"
done
exit "$status"
