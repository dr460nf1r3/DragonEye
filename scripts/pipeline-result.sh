#!/usr/bin/env bash
# Gives one result for the whole pipeline: pipeline-result.sh <git ref>, with the needs of the job as JSON on stdin.
# GitHub counts a skipped job as passed, so this names the jobs that may be skipped for the ref.
set -euo pipefail

case $1 in
refs/tags/*) may_skip='[]' ;;
refs/heads/main) may_skip='["release-tag"]' ;;
*) may_skip='["release-tag", "end-to-end"]' ;;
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
