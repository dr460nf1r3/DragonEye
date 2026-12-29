#!/usr/bin/env bash
# Creates the GitHub release of a tag: publish-release.sh <tag> <directory of sign-release.sh> [--check-only]
# SIGNED_CHECKSUMS is the output of sign-release.sh, and FDROID_CHECKSUM the one of build-fdroid-repo.sh. Each job of a
# run can replace the artifact with the files, but not these outputs. With --check-only, it only checks the files.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 2 ] || [ "$#:${3:-}" = 3:--check-only ] ||
	fail "usage: publish-release.sh <tag> <directory of sign-release.sh> [--check-only]"
tag=$1 signed=$2

files=("$signed"/*)
expected=("$signed/SHA256SUMS" "$signed/dragoneye-$tag-foss.apk" "$signed/dragoneye-$tag-full.apk" "$signed/dragoneye-$tag-wear.apk"
	"$signed/$(fdroid_archive)" "$signed/dragoneye-relay-$tag.tar.gz")
[ "$(printf '%s\n' "${files[@]}" | LC_ALL=C sort)" = "$(printf '%s\n' "${expected[@]}")" ] ||
	fail "$signed must have exactly the APKs of both flavors and of the watch app, the relay, the F-Droid repository and SHA256SUMS"
(cd "$signed" && sha256sum --check --strict SHA256SUMS) || fail "a file does not have its checksum in SHA256SUMS"
[ "$(grep --invert-match --fixed-strings "$(fdroid_archive)" "$signed/SHA256SUMS")" = "${SIGNED_CHECKSUMS:-}" ] ||
	fail "the files in $signed are not the files that sign-release.sh made"
[ "$(grep --fixed-strings "$(fdroid_archive)" "$signed/SHA256SUMS")" = "${FDROID_CHECKSUM:-}" ] ||
	fail "$(fdroid_archive) is not the archive that build-fdroid-repo.sh made"
[ $# = 2 ] || exit 0

# The approval can take days, and somebody can move the tag in this time.
commit=$(gh api "repos/$GITHUB_REPOSITORY/commits/refs/tags/$tag" --jq .sha)
[ "$commit" = "$(git rev-parse HEAD)" ] || fail "the tag $tag on GitHub is not the commit that was built and signed"

notes=$("$(dirname "$0")/changelog-section.sh" CHANGELOG.md "$tag")
# The logo and the link at the start of the file.
header=$(awk '/^## / { exit } /^</' CHANGELOG.md)
gh release create "$tag" "${files[@]}" --verify-tag --title "$tag" --notes "${header:+$header$'\n\n'}$notes"
