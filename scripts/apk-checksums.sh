#!/usr/bin/env bash
# Prints the SHA-256 checksums of the unsigned APKs and of the relay archive:
# apk-checksums.sh <directory> [<checksums>]
# The files have the same paths in the directory as in a repository that Gradle has built.
# With checksums, it fails if the files have others. The pipeline passes the files between jobs as an artifact, which
# each job of a run can replace. The checksums are an output of the build job, which no other job can change.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 1 ] || [ $# = 2 ] || fail "usage: apk-checksums.sh <directory> [<checksums>]"
files=()
for apk in "${apks[@]}"; do files+=("$(unsigned_apk "$apk")"); done
actual=$(cd "$1" && sha256sum "${files[@]}" "$(relay_archive)")
[ $# = 1 ] || [ "$actual" = "$2" ] || fail "the files in $1 are not the files that the job release-build made"
echo "$actual"
