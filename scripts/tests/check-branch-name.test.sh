#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

check() { "$scripts/check-branch-name.sh" "$1"; }

for branch in feat/base-spec fix/chart-zoom docs/screenshots ci/cache-gradle-9.9; do
	passes "check-branch-name: accepts $branch" check "$branch"
done
passes "check-branch-name: accepts the main branch" check main
passes "check-branch-name: accepts a branch of Renovate" check renovate/major-dependencies
passes "check-branch-name: accepts the branch of Weblate" check weblate-dragoneye-dragoneye
passes "check-branch-name: accepts the branch of the revert button of GitHub" check revert-19-feat/design-checks

for branch in work/chart-zoom ref/chart-zoom chart-zoom feat/ feature/chart-zoom feat/Chart_Zoom xfeat/zoom ""; do
	refuses "check-branch-name: refuses '$branch'" "Rename it to a type and a short description" check "$branch"
done

push() { PRE_COMMIT_REMOTE_BRANCH=$1 "$scripts/check-branch-name.sh"; }
passes "check-branch-name: accepts the push of a branch" push refs/heads/feat/chart-zoom
passes "check-branch-name: accepts the push of a release tag" push refs/tags/0.2.0
refuses "check-branch-name: refuses the push of a branch without a type" "'work/chart-zoom'" push refs/heads/work/chart-zoom
