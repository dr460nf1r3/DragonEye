#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

repository=$scripts/..
ci=.github/workflows/ci.yml

# broken <file> <sed expression> gives the check a copy of the repository with one defect.
broken() {
	rm -rf -- "${work:?}/copy"
	mkdir -p "$work/copy/docs"
	cp -r "$repository/.github" "$work/copy/.github"
	cp -r "$repository/docs/src" "$work/copy/docs/src"
	chmod -R u+w "$work/copy"
	sed --in-place "$2" "$work/copy/$1"
	! cmp --silent "$repository/$1" "$work/copy/$1" || {
		echo "the defect did not change $1"
		return 1
	}
	"$scripts/check-pipeline.sh" "$work/copy"
}
# switched_on applies the change of the owner to a copy.
switched_on() {
	broken docs/src/development.md '$ a text' || return
	(cd "$work/copy" && GIT_CEILING_DIRECTORIES=$work git apply .github/enable-triggers.patch) || return
	"$scripts/check-pipeline.sh" "$work/copy"
}

passes "check-pipeline: accepts the workflows" "$scripts/check-pipeline.sh" "$repository"
prints "check-pipeline: accepts the workflows after the switch" "The triggers are on" switched_on
refuses "check-pipeline: refuses an early trigger" "ci.yml must start only manually" \
	broken "$ci" 's/^  workflow_dispatch:/&\n  push:/'
refuses "check-pipeline: refuses an early trigger of the book" "docs.yml must start only manually" \
	broken .github/workflows/docs.yml 's/^  workflow_dispatch:/&\n  push:/'
refuses "check-pipeline: refuses a patch with another trigger" "must add the triggers" \
	broken .github/enable-triggers.patch 's/pull_request:/pull_request_target:/'
refuses "check-pipeline: refuses a patch that does not fit" "Make the patch again" \
	broken "$ci" 's/^name: Pipeline/name: Other/'
refuses "check-pipeline: refuses a secret in another job" "may read secrets" \
	broken "$ci" "s/run: nix run .#stack-test/&\n        env:\n          KEY: \${{ secrets.DRAGONEYE_KEYSTORE }}/"
refuses "check-pipeline: refuses the environment in another job" "may use an environment" \
	broken "$ci" 's/^    name: Release build/&\n    environment: release/'
refuses "check-pipeline: refuses a release without a tag" "for a tag only" \
	broken "$ci" "/^  release:/,\$ s/^    if: .*/    if: github.ref_type == 'branch'/"
refuses "check-pipeline: refuses a write permission in another job" "may have a write permission" \
	broken "$ci" 's/^    name: Release build/&\n    permissions: write-all/'
refuses "check-pipeline: refuses an action without a commit" "pin each action" \
	broken "$ci" 's/@[0-9a-f]\{40\}/@v7/'
refuses "check-pipeline: refuses a job that the result does not need" "need all jobs" \
	broken "$ci" 's/release-tag, gradle, stack-test/release-tag, stack-test/'
refuses "check-pipeline: refuses a new job name" "must have the names of all jobs" \
	broken "$ci" 's/name: Gradle check/name: Tests/'
