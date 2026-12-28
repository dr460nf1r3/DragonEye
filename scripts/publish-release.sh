#!/usr/bin/env bash
# Creates the GitHub release of a tag: publish-release.sh <tag> <directory of sign-release.sh>
# SIGNED_CHECKSUMS is the output of sign-release.sh. It proves that no later step changed an APK.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 2 ] || fail "usage: publish-release.sh <tag> <directory of sign-release.sh>"
tag=$1 signed=$2

files=("$signed"/*)
expected=("$signed/SHA256SUMS" "$signed/dragoneye-$tag-foss.apk" "$signed/dragoneye-$tag-full.apk" "$signed/dragoneye-$tag-wear.apk"
	"$signed/$(fdroid_archive)" "$signed/dragoneye-relay-$tag.tar.gz")
[ "$(printf '%s\n' "${files[@]}" | LC_ALL=C sort)" = "$(printf '%s\n' "${expected[@]}")" ] ||
	fail "$signed must have exactly the APKs of both flavors and of the watch app, the relay, the F-Droid repository and SHA256SUMS"
(cd "$signed" && sha256sum --check --strict SHA256SUMS) || fail "a file does not have its checksum in SHA256SUMS"
[ "$(grep --invert-match --fixed-strings "$(fdroid_archive)" "$signed/SHA256SUMS")" = "${SIGNED_CHECKSUMS:-}" ] ||
	fail "the files in $signed are not the files that sign-release.sh made"

# The approval can take days, and somebody can move the tag in this time.
commit=$(gh api "repos/$GITHUB_REPOSITORY/commits/tags/$tag" --jq .sha)
[ "$commit" = "$(git rev-parse HEAD)" ] || fail "the tag $tag on GitHub is not the commit that was built and signed"

notes=$("$(dirname "$0")/changelog-section.sh" CHANGELOG.md "$tag")
gh release create "$tag" "${files[@]}" --verify-tag --title "$tag" --notes "$notes"
