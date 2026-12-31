#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

export TMPDIR=$work/temporary
place=$work/place
mkdir "$TMPDIR"
new_repository 1.0.0
on_staged() { "$scripts/on-staged-files.sh" "$@"; }
status_of() {
	local status=0
	"$@" || status=$?
	echo "status $status"
}
# removed needs the path of a directory that existed, so a command that never ran cannot satisfy it.
removed() { [[ $(<"$place") = "$TMPDIR"/* ]] && [ -z "$(ls -A "$TMPDIR")" ]; }

refuses "on-staged-files: needs a command" "usage: on-staged-files.sh" on_staged

echo untracked >untracked
passes "on-staged-files: does not show an untracked file" on_staged test -e app/build.gradle.kts -a ! -e untracked

echo staged >file
git add file
echo unstaged >file
prints "on-staged-files: shows the staged content and not a later edit" "staged" on_staged grep --line-regexp staged file

prints "on-staged-files: passes the status of the command on" "status 3" \
	status_of on_staged sh -c "pwd >'$place' && exit 3"
passes "on-staged-files: removes its directory after a failure" removed

# Git gives the hook another index for these commits, and .git/index still has the old content.
git commit --quiet -m "feat: add a file"
cat >.git/hooks/pre-commit <<SH
#!/bin/sh
exec "$scripts/on-staged-files.sh" grep --line-regexp "\$EXPECTED" file
SH
chmod +x .git/hooks/pre-commit
EXPECTED=unstaged prints "on-staged-files: shows the content of git commit --all" "unstaged" \
	git commit --all -m "feat: change the file"
echo path >file
EXPECTED=path prints "on-staged-files: shows the content of git commit with a path" "path" \
	git commit -m "feat: change the file again" file
echo relative >file
cp .git/index .git/other-index
GIT_INDEX_FILE=.git/other-index git add file
GIT_INDEX_FILE=.git/other-index prints "on-staged-files: reads a relative index file" "relative" \
	on_staged grep --line-regexp relative file
