#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
export TMPDIR=$work/tmp unsigned_release
mkdir "$TMPDIR" "$work/bin"
unsigned_release=$(declare -f unsigned_release)

# A Gradle that makes the files of a release. LEAK is a shell expression whose value the relay archive then contains.
echo "#!$BASH" >"$work/bin/gradle"
cat >>"$work/bin/gradle" <<'SH2'
eval "$unsigned_release"
echo "$*" >>"$CALLS"
unsigned_release .
eval "echo ${LEAK:-}" >>relay/build/distributions/dragoneye-relay.tar.gz
SH2
chmod +x "$work/bin/gradle"
export PATH=$work/bin:$PATH CALLS=$work/calls LEAK=''
new_repository 1.2.3
printf 'build/\n' >.gitignore
git add .
git commit --quiet -m "chore: ignore the build"

check() {
	gradle first
	"$scripts/check-reproducible.sh"
}
passes "check-reproducible: accepts two equal builds" check
passes "check-reproducible: does not take the second build from a cache" grep --quiet -e --no-build-cache "$CALLS"
passes "check-reproducible: deletes the second build" test -z "$(ls -A "$TMPDIR")"
# shellcheck disable=SC2016 # The fake Gradle evaluates it.
LEAK='$PWD' refuses "check-reproducible: names the file that contains the directory" "dragoneye-relay.tar.gz" check
echo changed >app/build.gradle.kts
refuses "check-reproducible: refuses a change without a commit, because the second build does not have it" \
	"commit" check
