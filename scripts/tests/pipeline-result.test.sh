#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# result <ref> <event> <result of the tests> <result of end-to-end> <result of release-tag>
result() {
	jq --null-input --arg gradle "$3" --arg e2e "$4" --arg tag "$5" \
		'{gradle: {result: $gradle}, "end-to-end": {result: $e2e}, "release-tag": {result: $tag}}' |
		"$scripts/pipeline-result.sh" "$1" "$2"
}

passes "pipeline-result: a pull request needs no release tag" result refs/pull/7/merge pull_request success success skipped
refuses "pipeline-result: refuses a pull request without the emulator" "end-to-end: skipped" result refs/pull/7/merge pull_request success skipped skipped
passes "pipeline-result: main needs no release tag" result refs/heads/main push success success skipped
passes "pipeline-result: a tag needs no tests" result refs/tags/1.2.3 push skipped skipped success
refuses "pipeline-result: refuses a tag with a failed check" "release-tag: failure" result refs/tags/1.2.3 push skipped skipped failure
refuses "pipeline-result: refuses a failed job" "gradle: failure" result refs/pull/7/merge pull_request failure success skipped
refuses "pipeline-result: refuses a cancelled job" "gradle: cancelled" result refs/pull/7/merge pull_request cancelled success skipped
refuses "pipeline-result: refuses a skipped test" "gradle: skipped" result refs/pull/7/merge pull_request skipped success skipped
refuses "pipeline-result: refuses main without the emulator" "end-to-end: skipped" result refs/heads/main push success skipped skipped
refuses "pipeline-result: refuses a tag that was not checked" "release-tag: skipped" result refs/tags/1.2.3 push success success skipped

manual() { result "$1" workflow_dispatch "${@:2}"; }
passes "pipeline-result: a manual start on a branch needs no release tag" manual refs/heads/feat/new success success skipped
for state in skipped failure cancelled; do
	refuses "pipeline-result: refuses a manual start on a branch with the emulator $state" "end-to-end: $state" \
		manual refs/heads/feat/new success "$state" skipped
done
refuses "pipeline-result: refuses a manual start on main without the emulator" "end-to-end: skipped" \
	manual refs/heads/main success skipped skipped
refuses "pipeline-result: refuses a manual start on a tag that was not checked" "release-tag: skipped" \
	manual refs/tags/1.2.3 success success skipped
refuses "pipeline-result: needs the name of the event" "usage" "$scripts/pipeline-result.sh" refs/pull/7/merge
