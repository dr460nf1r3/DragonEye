#!/usr/bin/env bash
# Prints the SHA-256 checksums of the unsigned APKs of both flavors: apk-checksums.sh <directory> [<checksums>]
# With checksums, it fails if the APKs have others. The pipeline passes the APKs between jobs as an artifact, which
# each job of a run can replace. The checksums are an output of the build job, which no other job can change.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 1 ] || [ $# = 2 ] || fail "usage: apk-checksums.sh <directory> [<checksums>]"
actual=$(cd "$1" && sha256sum full/release/app-full-release-unsigned.apk foss/release/app-foss-release-unsigned.apk)
[ $# = 1 ] || [ "$actual" = "$2" ] || fail "the files in $1 are not the APKs that the job release-build made"
echo "$actual"
