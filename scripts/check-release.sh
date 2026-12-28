#!/usr/bin/env bash
# Checks that a tag can become a release: check-release.sh <tag> <environment.json>
# The JSON file is the answer of GitHub for the environment that has the signing key.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 2 ] || fail "usage: check-release.sh <tag> <environment.json>"
tag=$1 environment=$2

version=$(app_version)
[ "$tag" = "$version" ] || fail "the tag is $tag, but versionName is $version. Create the tag with the release command"

commit=$(git rev-parse --verify --quiet "refs/tags/$tag^{commit}") || fail "the tag $tag does not exist"
[ "$(git rev-parse HEAD)" = "$commit" ] || fail "the checkout is not the commit of the tag $tag"
git merge-base --is-ancestor "$commit" refs/remotes/origin/main || fail "the tag $tag is not on main"

expected_certificate "$(apk_certificate)" >/dev/null
expected_certificate "$(fdroid_certificate)" >/dev/null
"$(dirname "$0")/changelog-section.sh" CHANGELOG.md "$tag" >/dev/null

jq --exit-status 'any(.protection_rules[]?; .type == "required_reviewers" and (.reviewers | length > 0))' \
	"$environment" >/dev/null ||
	fail "the GitHub environment release has no required reviewer, so nobody approves the use of the signing key"

echo "$tag can be released"
