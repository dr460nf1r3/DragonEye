#!/usr/bin/env bash
# Runs a command in a temporary directory with the files of the git index, which are the files of the next commit:
# on-staged-files.sh <command> [<argument>...]
set -euo pipefail

fail() {
	echo "on-staged-files: $*" >&2
	exit 1
}

[ $# -gt 0 ] || fail "usage: on-staged-files.sh <command> [<argument>...]"
cd "$(git rev-parse --show-toplevel)"

files=$(mktemp -d)
trap 'rm -rf -- "${files:?}"' EXIT
# git commit can set GIT_INDEX_FILE to a path relative to the root, so this runs before the change of the directory.
git checkout-index --all --prefix="$files/"
cd "$files"
"$@"
