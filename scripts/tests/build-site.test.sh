#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/tests/fdroid-lib.sh
source "$scripts/tests/fdroid-lib.sh"

mkdir "$work/none" "$work/book"
echo book >"$work/book/index.html"
use_test_key apk
use_fdroid_key fdroid
fdroid_project
passes "build-site: has a repository for the test" release_of 1.0.0 "$work/none"

build_site() {
	rm -rf -- "${work:?}/site"
	"$scripts/build-site.sh" "$work/book" "$1" "$work/site"
}
passes "build-site: builds the book alone before the first release" build_site "$work/none"
passes "build-site: has the book and nothing else" diff --recursive "$work/book" "$work/site"
passes "build-site: builds the book and the repository" build_site "$work/signed-1.0.0"
passes "build-site: has the repository at its address" "$scripts/check-fdroid-repo.sh" "$work/site/fdroid/repo"
passes "build-site: has the book next to it" grep --quiet book "$work/site/index.html"

use_fdroid_key other
refuses "build-site: refuses a repository with another key" "the certificate of entry.jar" build_site "$work/signed-1.0.0"
passes "build-site: leaves no website after a failure" test ! -e "$work/site"
refuses "build-site: refuses a missing download" "does not exist" build_site "$work/missing"
ln -s index.html "$work/book/link.html"
refuses "build-site: refuses a link in the book" "GitHub Pages refuses" build_site "$work/none"
rm "$work/book/link.html"
mkdir "$work/book/fdroid"
refuses "build-site: refuses a page of the book at the address" "the book has a page" build_site "$work/none"
