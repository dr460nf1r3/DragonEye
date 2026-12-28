#!/usr/bin/env bash
# Prints what changed in a version, without its heading: changelog-section.sh <CHANGELOG.md> <version> [--or-nothing]
# The GitHub release, the F-Droid repository and the APK all get this text. Without the section it fails, or with
# --or-nothing it prints nothing, because a build of the first version comes before its release.
set -euo pipefail
source "$(dirname "$0")/release-lib.sh"

[ $# = 2 ] || { [ $# = 3 ] && [ "$3" = --or-nothing ]; } ||
	fail "usage: changelog-section.sh <CHANGELOG.md> <version> [--or-nothing]"
changelog=$1 version=$2

section=''
if [ -f "$changelog" ]; then
	section=$(awk -v start="## [$version]" \
		'index($0, "## ") == 1 { inside = index($0, start) == 1; next } inside && (NF || found) { found = 1; print }' \
		"$changelog")
fi
if [ -n "$section" ]; then
	echo "$section"
else
	[ $# = 3 ] || fail "$changelog has no section for $version. scripts/release.sh writes it"
fi
