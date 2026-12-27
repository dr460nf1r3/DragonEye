#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# result <ref> <result of the tests> <result of end-to-end> <result of release-tag>
result() {
	jq --null-input --arg gradle "$2" --arg e2e "$3" --arg tag "$4" \
		'{gradle: {result: $gradle}, "end-to-end": {result: $e2e}, "release-tag": {result: $tag}}' |
		"$scripts/pipeline-result.sh" "$1"
}

passes "pipeline-result: a pull request needs no emulator" result refs/pull/7/merge success skipped skipped
passes "pipeline-result: main needs no release tag" result refs/heads/main success success skipped
passes "pipeline-result: a tag has all jobs" result refs/tags/1.2.3 success success success
refuses "pipeline-result: refuses a failed job" "gradle: failure" result refs/pull/7/merge failure skipped skipped
refuses "pipeline-result: refuses a cancelled job" "gradle: cancelled" result refs/pull/7/merge cancelled skipped skipped
refuses "pipeline-result: refuses a skipped test" "gradle: skipped" result refs/pull/7/merge skipped skipped skipped
refuses "pipeline-result: refuses main without the emulator" "end-to-end: skipped" result refs/heads/main success skipped skipped
refuses "pipeline-result: refuses a tag that was not checked" "release-tag: skipped" result refs/tags/1.2.3 success success skipped
