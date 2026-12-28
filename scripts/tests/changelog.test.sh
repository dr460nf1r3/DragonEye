#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The limit is in characters and not in bytes.
export LC_ALL=C.UTF-8
changelog=$work/CHANGELOG.md
cat >"$changelog" <<'MD'
# Changelog

## [1.10.0] - 2026-12-27

### Features

- Newer

## [1.1.0] - 2026-12-26

### Features

- Chart: Zoom with two fingers

### Bug fixes

- A text with ## [1.0.0] in it

## [1.0.0] - 2026-12-25

## [0.9.0] - 2026-12-24

- Older
MD
section() { "$scripts/changelog-section.sh" "$changelog" "$@"; }
fdroid() { "$scripts/fdroid-changelog.sh" "$changelog" "$@"; }
is_text() { diff <(printf '%s' "${1:+$1$'\n'}") <("${@:2}"); }
fits() { [ "$("$@" | wc --chars)" -le 500 ]; }

text='### Features

- Chart: Zoom with two fingers

### Bug fixes

- A text with ## [1.0.0] in it'
passes "changelog: prints the section of the version only" is_text "$text" section 1.1.0
passes "changelog: prints the last section" is_text "- Older" section 0.9.0
# A dot of the version must not match another character.
refuses "changelog: refuses a version without a section" "has no section for 1.1.1" section 1.1.1
refuses "changelog: refuses the start of another version" "has no section for 1.1" section 1.1
refuses "changelog: refuses an empty section" "has no section for 1.0.0" section 1.0.0
passes "changelog: gives nothing to a build before the release" is_text "" section 1.1.1 --or-nothing
rm -f "$work/missing.md"
passes "changelog: gives nothing to a build before the first release" \
	is_text "" "$scripts/changelog-section.sh" "$work/missing.md" 1.1.1 --or-nothing

link='https://github.com/dr460nf1r3/dragoneye/releases/tag/1.1.0'
passes "changelog: gives F-Droid the same section with a link" is_text "$text

$link" fdroid 1.1.0
refuses "changelog: gives F-Droid no version without a section" "has no section for 1.1.1" fdroid 1.1.1
{
	printf '## [2.0.0] - 2026-12-27\n\n'
	for number in {1..40}; do echo "- Chänge $number of the app"; done
} >"$changelog"
passes "changelog: cuts the text for F-Droid at 500 characters" fits fdroid 2.0.0
prints "changelog: keeps the first line for F-Droid" "- Chänge 1 of the app" fdroid 2.0.0
passes "changelog: cuts at the end of a line" test "$(fdroid 2.0.0 | grep --count '^- Chänge [0-9]* of the app$')" -ge 15
passes "changelog: writes no part of a line" test "$(fdroid 2.0.0 | grep --count '^- ')" = \
	"$(fdroid 2.0.0 | grep --count 'of the app$')"
prints "changelog: keeps the link after a cut" "releases/tag/2.0.0" fdroid 2.0.0
{
	printf '## [3.0.0] - 2026-12-27\n\n- '
	printf 'word %.0s' {1..200}
} >"$changelog"
passes "changelog: gives F-Droid only the link for a very long line" is_text "${link/1.1.0/3.0.0}" fdroid 3.0.0
