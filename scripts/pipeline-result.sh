#!/usr/bin/env bash
# Gives one result for the whole pipeline: pipeline-result.sh <git ref> <event>, with the needs of the job as JSON on
# stdin. GitHub counts a skipped job as passed, so this names the jobs that may be skipped for the ref and the event.
set -euo pipefail

[ $# = 2 ] || {
	echo "usage: pipeline-result.sh <git ref> <event>" >&2
	exit 1
}
case $2:$1 in
*:refs/tags/*) may_skip='[]' ;;
pull_request:*) may_skip='["release-tag", "end-to-end"]' ;;
*) may_skip='["release-tag"]' ;;
esac

wrong=$(jq --raw-output --argjson may_skip "$may_skip" '
	to_entries[]
	| select(.value.result != "success" and (.value.result != "skipped" or (.key | IN($may_skip[]) | not)))
	| "\(.key): \(.value.result)"')
if [ -n "$wrong" ]; then
	echo "These jobs did not pass:"
	echo "$wrong"
	exit 1
fi
echo "All jobs passed"
