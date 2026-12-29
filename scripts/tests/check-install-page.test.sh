#!/usr/bin/env bash
# Runs check-install-page.sh on the real page and on a copy with each mistake.
# shellcheck disable=SC2016 # The page and the script have these characters.
set -euo pipefail
source "$(dirname "$0")/test-lib.sh"

root=$(cd "$scripts/.." && pwd)
check=$scripts/check-install-page.sh
page=$work/docs/src/content/docs/install.md
certificate=$work/.github/fdroid-certificate.sha256
address=https://apps.example/fdroid/repo
fingerprint=$(printf 'ab%.0s' {1..32})

new_page() {
	mkdir -p "$work/docs/src/content/docs" "$work/.github" "$work/fdroid" "$work/scripts"
	cp "$scripts/publish-release.sh" "$work/scripts/"
	echo "repo_url: $address" >"$work/fdroid/config.yml"
	printf 'Use `-full\\.apk$` or `-foss\\.apk$`.\n' >"$page"
	echo 'Install `dragoneye-<version>-wear.apk`.' >"$work/docs/src/content/docs/watch.md"
	rm -f "$certificate"
}

with_key() {
	echo "$fingerprint" >"$certificate"
	echo "<$address?fingerprint=${1:-${fingerprint^^}}>" >>"$page"
}

new_page
passes "a page before the key exists" "$check" "$work"

with_key
passes "a page with the fingerprint of the key" "$check" "$work"

new_page
echo "$fingerprint" >"$certificate"
refuses "a page without the link after the key exists" "$address?fingerprint=${fingerprint^^}" "$check" "$work"

new_page
with_key "$(printf 'CD%.0s' {1..32})"
refuses "a page with the fingerprint of another key" "another fingerprint" "$check" "$work"

new_page
with_key
rm "$certificate"
refuses "a link without a key" "no key" "$check" "$work"

new_page
echo "The repository is $address" >>"$page"
refuses "a link that has no fingerprint" "without its fingerprint" "$check" "$work"

new_page
printf 'Use `full` or `-foss\\.apk$`.\n' >"$page"
refuses "a page without a filter" "-full\\.apk$" "$check" "$work"

new_page
sed -i 's/dragoneye-$tag-foss/dragoneye-foss-$tag/' "$work/scripts/publish-release.sh"
refuses "a filter that finds no file of a release" "finds 0 files" "$check" "$work"

new_page
echo "Install dragoneye.apk on the watch." >"$work/docs/src/content/docs/watch.md"
refuses "a watch page without the file of the release" "dragoneye-<version>-wear.apk" "$check" "$work"

passes "the page of this repository" "$check" "$root"
