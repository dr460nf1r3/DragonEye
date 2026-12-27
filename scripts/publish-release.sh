#!/usr/bin/env bash
# Creates the GitHub release of a tag: publish-release.sh <tag> <directory with the signed APKs>
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 2 ] || fail "usage: publish-release.sh <tag> <directory with the signed APKs>"
tag=$1 signed=$2

files=("$signed"/*)
expected=("$signed/SHA256SUMS" "$signed/dragoneye-$tag-foss.apk" "$signed/dragoneye-$tag-full.apk")
[ "$(printf '%s\n' "${files[@]}" | LC_ALL=C sort)" = "$(printf '%s\n' "${expected[@]}")" ] ||
	fail "$signed must have exactly the APKs of both flavors and SHA256SUMS"
(cd "$signed" && sha256sum --check --strict SHA256SUMS) || fail "an APK does not have its checksum in SHA256SUMS"

# The approval can take days, and somebody can move the tag in this time.
commit=$(gh api "repos/$GITHUB_REPOSITORY/commits/tags/$tag" --jq .sha)
[ "$commit" = "$(git rev-parse HEAD)" ] || fail "the tag $tag on GitHub is not the commit that was built and signed"

notes=$(git cliff --current --strip header)
gh release create "$tag" "${files[@]}" --verify-tag --title "$tag" --notes "$notes"
