#!/usr/bin/env bash
# Checks that an F-Droid repository is complete and has our signature: check-fdroid-repo.sh <directory>
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 1 ] || fail "usage: check-fdroid-repo.sh <directory>"
use_build_tools
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT
# The path is relative to the project, so it needs its full form before the script leaves the directory.
certificate=$(realpath --canonicalize-missing "$(fdroid_certificate)")
cd "$1"

unusual=$(find . ! -type f ! -type d)
[ -z "$unusual" ] || fail "$unusual is not a normal file"
for index in entry.jar index-v1.jar; do
	# fdroidserver signs a JAR file, which apksigner only accepts as an APK of these versions of Android.
	check_signature "$index" "$certificate" --min-sdk-version 23 --max-sdk-version 24
done
# A client reads the copy in the JAR file, because only this one has the signature.
(cd "$work" && jar --extract --file "$OLDPWD/entry.jar" entry.json)
cmp --silent "$work/entry.json" entry.json || fail "entry.json is not the signed entry.json in entry.jar"
index=$(jq --raw-output '.index.sha256' entry.json)
sha256sum --check --status <<<"$index  index-v2.json" || fail "index-v2.json is not the one that entry.json names"

jq --raw-output '.packages[].versions[].file | "\(.sha256) \(.name | ltrimstr("/"))"' index-v2.json >"$work/files"
while read -r checksum name; do
	sha256sum --check --status <<<"$checksum  $name" || fail "$name is not the file in the index"
done <"$work/files"
unknown=$(find . -name '*.apk' -printf '%P\n' | grep --invert-match --line-regexp --fixed-strings \
	--file <(cut -d ' ' -f 2 "$work/files") || true)
[ -z "$unknown" ] || fail "$unknown is not in the index"
