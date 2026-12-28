#!/usr/bin/env bash
# Prints what changed in a version for a client of F-Droid, which shows 500 characters:
# fdroid-changelog.sh <CHANGELOG.md> <version>
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"
# Without a UTF-8 locale, bash counts bytes.
export LC_ALL=C.UTF-8

[ $# = 2 ] || fail "usage: fdroid-changelog.sh <CHANGELOG.md> <version>"
section=$("$(dirname "$0")/changelog-section.sh" "$1" "$2")
link=$(release_page "$2")

text=''
while IFS= read -r line; do
	# The empty line before the link needs two characters, and the end of the text one.
	((${#text} + ${#line} + ${#link} + 3 <= 500)) || break
	text+=$line$'\n'
done <<<"$section"
if [ -n "$text" ]; then printf '%s\n' "$text"; fi
echo "$link"
