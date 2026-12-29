#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/tests/fdroid-lib.sh
source "$scripts/tests/fdroid-lib.sh"

mkdir "$work/none" "$work/documentation"
echo documentation >"$work/documentation/index.html"
use_test_key apk
use_fdroid_key fdroid
fdroid_project
passes "build-site: has a repository for the test" release_of 1.0.0 "$work/none"

build_site() {
	rm -rf -- "${work:?}/site"
	"$scripts/build-site.sh" "$work/documentation" "$1" "$work/site"
}
passes "build-site: builds the documentation alone before the first release" build_site "$work/none"
passes "build-site: has the documentation and nothing else" diff --recursive "$work/documentation" "$work/site"
passes "build-site: builds the documentation and the repository" build_site "$work/signed-1.0.0"
passes "build-site: has the repository at its address" "$scripts/check-fdroid-repo.sh" "$work/site/fdroid/repo"
passes "build-site: has the documentation next to it" grep --quiet documentation "$work/site/index.html"

use_fdroid_key other
refuses "build-site: refuses a repository with another key" "the certificate of entry.jar" build_site "$work/signed-1.0.0"
passes "build-site: leaves no website after a failure" test ! -e "$work/site"
refuses "build-site: refuses a missing download" "does not exist" build_site "$work/missing"
ln -s index.html "$work/documentation/link.html"
refuses "build-site: refuses a link in the documentation" "GitHub Pages refuses" build_site "$work/none"
rm "$work/documentation/link.html"
mkdir "$work/documentation/fdroid"
refuses "build-site: refuses a page of the documentation at the address" "the documentation has a page" build_site "$work/none"
