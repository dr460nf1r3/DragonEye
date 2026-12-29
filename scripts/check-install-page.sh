#!/usr/bin/env bash
# Section 6 of docs/specs/update-channel.md: the page "Install and update" has the right repository, key and file names,
# and the page "Watch" has the name of its file.
# check-install-page.sh <root of the repository>
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

cd "${1:-.}"
page=docs/src/content/docs/install.md
certificate=.github/fdroid-certificate.sha256
address=$(sed -n 's/^repo_url: //p' fdroid/config.yml)
[ -n "$address" ] || fail "fdroid/config.yml has no repo_url"

count_of() { { grep --only-matching --fixed-strings -- "$1" "$page" || true; } | wc -l; }

links=$(count_of "$address")
if [ -e "$certificate" ]; then
	link="$address?fingerprint=$(expected_certificate "$certificate" | tr '[:lower:]' '[:upper:]')"
	correct=$(count_of "$link")
	((links > 0)) || fail "$page has no link to the F-Droid repository. Add $link"
	((links == correct)) || fail "$page has a link with another fingerprint. Replace it with $link"
elif grep --quiet --fixed-strings -- "$address?fingerprint=" "$page"; then
	fail "$page has a fingerprint, but there is no key. Add $certificate, which has the SHA-256 fingerprint of the certificate of the repository key"
elif ((links > 0)); then
	fail "$page has the address of the F-Droid repository without its fingerprint. A client then trusts the first key it sees"
fi

# The files that publish-release.sh expects, with a version in place of the tag.
# shellcheck disable=SC2016 # The script has the name of the variable.
mapfile -t names < <(grep --only-matching --perl-regexp 'dragoneye-\$tag-\w+\.apk' scripts/publish-release.sh | sed 's/\$tag/1.2.3/')
for flavor in full foss; do
	filter="-$flavor\\.apk\$"
	grep --quiet --fixed-strings -- "\`$filter\`" "$page" || fail "$page does not have the filter $filter for Obtainium"
	found=$(printf '%s\n' "${names[@]}" | grep --count --extended-regexp -e "$filter" || true)
	((found == 1)) || fail "the filter $filter of $page finds $found files of a release, not 1. Correct the filter or the name in scripts/publish-release.sh"
done
grep --quiet --fixed-strings -- "dragoneye-<version>-wear.apk" docs/src/content/docs/watch.md ||
	fail "docs/src/content/docs/watch.md does not have the file dragoneye-<version>-wear.apk of a release"
echo "install page ok"
