#!/usr/bin/env bash
# Uploads the relay to a cache of a Gradient server: publish-relay-cache.sh <tag> <store path> <cache>
# GRADIENT_SERVER is the address of the server, and GRADIENT_TOKEN the API key for the cache.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 3 ] || fail "usage: publish-relay-cache.sh <tag> <store path> <cache>"
tag=$1 path=$2 cache=$3

[ "$tag" = "$(app_version)" ] || fail "the tag $tag is not the version in $version_file"
[[ $path =~ ^/nix/store/([0-9a-z]{32})-dragoneye-relay-"$tag"$ ]] || fail "'$path' is not the relay of the version $tag"
hash=${BASH_REMATCH[1]}

# Without the option, the command also uploads Java and glibc, which cache.nixos.org has.
gradient cache upload --no-closure "$cache" "$path"
# The garbage collection of the server deletes an upload that no build of the server needs.
gradient cache nar pin "$cache" "$hash"
