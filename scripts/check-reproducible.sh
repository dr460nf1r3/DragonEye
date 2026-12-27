#!/usr/bin/env bash
# Builds the files of a release a second time, in a new clone in another directory, and compares both builds. Gradle must
# have made :app:assembleFullRelease, :app:assembleFossRelease and :relay:distTar in the current directory before.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"
scripts=$(cd "$(dirname "$0")" && pwd)

[ $# = 0 ] || fail "usage: check-reproducible.sh"
[ -z "$(git status --porcelain)" ] || fail "commit your changes first, because the second build is a clone"
first=$("$scripts/apk-checksums.sh" .)

work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT
git clone --quiet . "$work/second"
# The outputs of the first build are in the build cache, and a comparison with a copy proves nothing.
(cd "$work/second" && gradle --no-build-cache :app:assembleFullRelease :app:assembleFossRelease :relay:distTar)
second=$("$scripts/apk-checksums.sh" "$work/second")

diff <(echo "$first") <(echo "$second") || fail "the two builds are not equal. The lines above have the files that differ"
echo "Both builds are equal"
