#!/usr/bin/env bash
# Gets the F-Droid repository of the latest release: fetch-fdroid-repo.sh <new directory>
# The directory stays empty if there is no release. Each other failure stops the pipeline, because a repository without
# the versions before would take them from the users.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 1 ] || fail "usage: fetch-fdroid-repo.sh <new directory>"
[ ! -e "$1" ] || fail "$1 exists already"
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT

url=https://github.com/${GITHUB_REPOSITORY:?}/releases/latest/download/$(fdroid_archive)
status=$(curl --silent --show-error --location --proto =https --retry 3 --max-time 600 \
	--output "$work/archive" --write-out '%{http_code}' "$url") || fail "$url cannot be downloaded"
mkdir "$1"
case $status in
200) mv "$work/archive" "$1/$(fdroid_archive)" ;;
404) echo "::notice::No release has $(fdroid_archive), so the F-Droid repository starts without an older version" ;;
*) fail "$url answered with the status $status" ;;
esac
