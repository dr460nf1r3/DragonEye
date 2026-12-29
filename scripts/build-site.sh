#!/usr/bin/env bash
# Puts the documentation and the F-Droid repository of the latest release into one website:
# build-site.sh <directory with the documentation> <directory of fetch-fdroid-repo.sh> <new directory>
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 3 ] || fail "usage: build-site.sh <directory with the documentation> <directory of fetch-fdroid-repo.sh> <new directory>"
documentation=$1 release=$2 site=$3
[ ! -e "$site" ] || fail "$site exists already"
[ -d "$release" ] || fail "$release does not exist. fetch-fdroid-repo.sh makes it"

work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT
cp --recursive "$documentation" "$work/site"
chmod --recursive u+w "$work/site"
[ ! -e "$work/site/fdroid" ] || fail "the documentation has a page at the address of the F-Droid repository"
if [ -e "$release/$(fdroid_archive)" ]; then
	mkdir "$work/site/fdroid"
	tar --extract --gzip --no-same-owner --file "$release/$(fdroid_archive)" --directory "$work/site/fdroid" repo
	"$(dirname "$0")/check-fdroid-repo.sh" "$work/site/fdroid/repo"
else
	echo "There is no F-Droid repository yet, so the website only has the documentation"
fi
[ -z "$(find "$work/site" ! -type f ! -type d)" ] || fail "the website has a file that GitHub Pages refuses"
mv "$work/site" "$site"
