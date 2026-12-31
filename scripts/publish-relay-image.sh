#!/usr/bin/env bash
# Pushes the image of the relay and prints its digest: publish-relay-image.sh <tag> <OCI layout> <repository>
# The layout is the package relay-image-index of the flake. GH_TOKEN is the token for the registry.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 3 ] || fail "usage: publish-relay-image.sh <tag> <OCI layout> <repository>"
tag=$1 layout=$2 repository=$3

[ "$tag" = "$(app_version)" ] || fail "the tag $tag is not the version in $version_file"
architectures=$(jq --raw-output '[.manifests[].platform.architecture] | sort | join(" ")' "$layout/index.json")
[ "$architectures" = "amd64 arm64" ] || fail "$layout must have an image for amd64 and one for arm64"

DOCKER_CONFIG=$(mktemp -d)
export DOCKER_CONFIG
trap 'rm -rf -- "${DOCKER_CONFIG:?}"' EXIT
crane auth login "${repository%%/*}" --username "$GITHUB_ACTOR" --password-stdin <<<"$GH_TOKEN" >&2

crane push --index "$layout" "$repository:$tag" >&2
digest=$(crane digest "$repository:$tag")
[ "$digest" = "sha256:$(sha256sum "$layout/index.json" | cut -d ' ' -f 1)" ] ||
	fail "the registry has the digest $digest, which is not the one of $layout"
# Last, so a failure before it leaves latest at the release before.
crane tag "$repository:$tag" latest >&2
echo "digest=$digest"
