#!/usr/bin/env bash
# Checks the name of a branch, or the ref that the pre-push hook of prek sends to the server.
set -euo pipefail

ref=${1-${PRE_COMMIT_REMOTE_BRANCH-}}
types="feat|fix|docs|style|refactor|perf|test|build|ci|chore"

case "$ref" in refs/tags/*) exit 0 ;; esac
branch=${ref#refs/heads/}

# Renovate, Weblate and the revert button of GitHub choose the name themselves.
if [[ $branch =~ ^(main|renovate/.+|weblate-.+|revert-[0-9]+-.+|($types)/[a-z0-9][a-z0-9._-]*)$ ]]; then
	exit 0
fi

echo "branch name '$branch' is not permitted. Rename it to a type and a short description, for example feat/chart-zoom"
echo "types: ${types//|/, }"
exit 1
