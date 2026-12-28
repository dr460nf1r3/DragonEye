#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
export TMPDIR=$work/tmp
mkdir -p "$TMPDIR" "$work/bin" "$work/repository/scripts" "$work/repository/nix"
cp "$scripts/update-relay-lock.sh" "$work/repository/scripts"
lock=$work/repository/nix/relay-deps.json

# A Gradle that downloads the files of $DOWNLOADS, with an address and the path in its cache on each line.
cat >"$work/bin/gradle" <<'SH2'
#!/bin/sh
[ "$1" = --gradle-user-home ] || exit 3
echo "Starting"
while read -r address path; do
	echo "Downloading $address to /tmp/part"
	[ "$path" != missing ] || continue
	mkdir -p "$2/caches/modules-2/files-2.1/$(dirname "$path")"
	echo "$address" >"$2/caches/modules-2/files-2.1/$path"
done <"$DOWNLOADS"
[ "$GRADLE_STATUS" = 0 ] || echo "Could not resolve the library"
exit "$GRADLE_STATUS"
SH2
# The checksum of a file is the address that the fake Gradle wrote to it.
cat >"$work/bin/nix" <<'SH2'
#!/bin/sh
[ "$1 $2" = "hash file" ] && [ "$NIX_STATUS" = 0 ] || {
	echo "error: cannot read the file" >&2
	exit 1
}
shift 2
sed 's/^/sha256-of-/' "$@"
SH2
chmod +x "$work"/bin/*
export PATH=$work/bin:$PATH DOWNLOADS=$work/downloads GRADLE_STATUS=0 NIX_STATUS=0

maven=https://repo.example.org/maven2
cat >"$DOWNLOADS" <<TXT
$maven/org/one/library/1.0/library-1.0.jar org.one/library/1.0/aaaa/library-1.0.jar
$maven/org/one/library/1.0/library-1.0.pom org.one/library/1.0/bbbb/library-1.0.pom
$maven/org/two/library/1.0/library-1.0.jar org.two/library/1.0/cccc/library-1.0.jar
$maven/org/two/renamed/2.0/renamed-2.0.jar org.two/renamed/2.0/dddd/renamed-jvm.jar
TXT

update() { "$work/repository/scripts/update-relay-lock.sh"; }
is_complete() {
	jq --exit-status --argjson count "$(wc -l <"$DOWNLOADS")" \
		'length == $count and all(to_entries[]; .value == "sha256-of-" + .key)' "$lock"
}
# unchanged <name> <text> is a refusal that must leave the old list and no temporary file.
unchanged() {
	echo old >"$lock"
	refuses "update-relay-lock: $1" "$2" update
	[ "$(<"$lock")" = old ] || failed "update-relay-lock: $1" "it wrote to the list"
	[ -z "$(ls -A "$TMPDIR")" ] || failed "update-relay-lock: $1" "it left a temporary file"
}

prints "update-relay-lock: writes the list" "nix/relay-deps.json has 4 files" update
passes "update-relay-lock: gives each address the checksum of its own file" is_complete
passes "update-relay-lock: deletes the home of Gradle" test -z "$(ls -A "$TMPDIR")"

GRADLE_STATUS=1 unchanged "shows the log of a failed build" "Could not resolve the library"
echo "$maven/org/one/lost/1.0/lost-1.0.jar missing" >>"$DOWNLOADS"
unchanged "refuses an address without a file" "Gradle has 0 files of $maven/org/one/lost/1.0/lost-1.0.jar"
sed --in-place '$ d' "$DOWNLOADS"
echo "$maven/org/one/library/1.0/library-1.0.jar org.one/library/1.0/eeee/library-1.0.jar" >>"$DOWNLOADS"
unchanged "refuses an address with two files" "Gradle has 2 files of $maven/org/one/library/1.0/library-1.0.jar"
sed --in-place '$ d' "$DOWNLOADS"
NIX_STATUS=1 unchanged "keeps the list if a checksum is missing" "cannot read the file"
: >"$DOWNLOADS"
unchanged "names a build without a download" "the log of Gradle has no download"
