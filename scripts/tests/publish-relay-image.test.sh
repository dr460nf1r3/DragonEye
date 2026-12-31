#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

export GITHUB_ACTOR=test GH_TOKEN=test-token

# layout <architectures...> makes an OCI layout with an empty image for each of them.
layout() {
	local architecture manifests=()
	rm -rf -- "${work:?}/layout"
	mkdir -p "$work/layout/blobs/sha256"
	echo '{"imageLayoutVersion": "1.0.0"}' >"$work/layout/oci-layout"
	for architecture in "$@"; do
		config=$(blob "{\"os\": \"linux\", \"architecture\": \"$architecture\", \"rootfs\": {\"type\": \"layers\", \"diff_ids\": []}}" \
			application/vnd.oci.image.config.v1+json)
		manifest=$(blob "{\"schemaVersion\": 2, \"mediaType\": \"application/vnd.oci.image.manifest.v1+json\", \"config\": $config, \"layers\": []}" \
			application/vnd.oci.image.manifest.v1+json)
		manifests+=("$(jq --compact-output --arg architecture "$architecture" \
			'.platform = {os: "linux", architecture: $architecture}' <<<"$manifest")")
	done
	printf '%s\n' "${manifests[@]}" | jq --slurp --compact-output \
		'{schemaVersion: 2, mediaType: "application/vnd.oci.image.index.v1+json", manifests: .}' >"$work/layout/index.json"
}
# blob <content> <media type> stores a file of the layout and prints its descriptor.
blob() {
	local digest
	digest=$(printf '%s' "$1" | sha256sum | cut -d ' ' -f 1)
	printf '%s' "$1" >"$work/layout/blobs/sha256/$digest"
	printf '{"mediaType": "%s", "digest": "sha256:%s", "size": %s}' "$2" "$digest" "$(printf '%s' "$1" | wc --bytes)"
}
publish() { "$scripts/publish-relay-image.sh" "$1" "$work/layout" "$repository"; }
digest_of() { crane digest "$repository:$1"; }

# The loop can read the file before the shell in the background creates it.
: >"$work/registry"
crane registry serve --address 127.0.0.1:0 >"$work/registry" 2>&1 &
registry=$!
trap 'kill "$registry"; rm -rf -- "${work:?}"' EXIT
port=
for _ in {1..100}; do
	port=$(sed -nE 's/.*serving on port ([0-9]+).*/\1/p' "$work/registry")
	[ -z "$port" ] || break
	sleep 0.1
done
[ -n "$port" ] || failed "publish-relay-image" "the registry of the test did not start"
repository=127.0.0.1:$port/relay

new_repository 1.2.3
layout amd64 arm64
expected=sha256:$(sha256sum "$work/layout/index.json" | cut -d ' ' -f 1)
prints "publish-relay-image: prints the digest of the layout" "digest=$expected" publish 1.2.3
prints "publish-relay-image: makes a tag for the version" "$expected" digest_of 1.2.3
prints "publish-relay-image: makes the version the latest one" "$expected" digest_of latest
passes "publish-relay-image: can run again after a failure of a later step" publish 1.2.3

refuses "publish-relay-image: refuses a tag that is not the version" "is not the version" publish 1.2.4
layout amd64
refuses "publish-relay-image: refuses an image for one processor only" "one for arm64" publish 1.2.3
prints "publish-relay-image: keeps the image after a refusal" "$expected" digest_of latest
