#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The sandbox has no flake to format the changelog with.
mkdir "$work/bin"
printf '#!/bin/sh\nexit 0\n' >"$work/bin/nix"
chmod +x "$work/bin/nix"
export PATH=$work/bin:$PATH

new_repository 0.1.0
cp "$scripts/../cliff.toml" .
git add .
git commit --quiet -m "docs: describe the app"
git commit --quiet --allow-empty -m "fix(chart): keep the zoom"
git commit --quiet --allow-empty -m "feat: merge another branch"
passes "release: makes a tag" "$scripts/release.sh" 0.2.0
prints "release: writes the version" 'versionName = "0.2.0"' cat app/build.gradle.kts
prints "release: the tag is annotated and on the release commit" "chore(release): 0.2.0" git log -1 --format=%s 0.2.0
prints "release: the tag has a tag object" tag git cat-file -t 0.2.0
prints "release: writes the changelog of the version" "- Add the app" \
	"$scripts/changelog-section.sh" CHANGELOG.md 0.2.0
prints "release: names the part of the app" "- Chart: Keep the zoom" cat CHANGELOG.md
passes "release: puts the features before the corrections" \
	awk '/Features/ { features = NR } /Bug fixes/ { fixes = NR } END { exit !(features && features < fixes) }' CHANGELOG.md
passes "release: leaves out what a user does not see" \
	test "$(grep --ignore-case --count "describe\|merge" CHANGELOG.md)" = 0
refuses "release: refuses a tag that exists" "exists already" "$scripts/release.sh" 0.2.0
refuses "release: refuses a minor number without room in versionCode" "below 100" "$scripts/release.sh" 0.100.0
refuses "release: refuses a patch number without room in versionCode" "below 100" "$scripts/release.sh" 0.2.100
refuses "release: refuses a version that Android would not install as an update" "not higher" "$scripts/release.sh" 0.1.9
git commit --quiet --allow-empty -m "build: update a library"
passes "release: makes a release without a visible change" "$scripts/release.sh" 0.2.1
prints "release: says that a release has no visible change" "- Updates of the libraries and internal changes" \
	"$scripts/changelog-section.sh" CHANGELOG.md 0.2.1
sed -i "s/- Add the app/- The first text, corrected by hand/" CHANGELOG.md
git commit --quiet --all -m "fix: open the app"
passes "release: makes a release after a correction of the changelog" "$scripts/release.sh" 0.2.2
prints "release: keeps the sections of the versions before" "- The first text, corrected by hand" \
	"$scripts/changelog-section.sh" CHANGELOG.md 0.2.0
passes "release: puts the new section first" \
	awk '/^## \[0.2.2\]/ { new = NR } /^## \[0.2.1\]/ { old = NR } END { exit !(new && new < old) }' CHANGELOG.md
passes "release: writes the header of the changelog once" test "$(grep --count "^# Changelog" CHANGELOG.md)" = 1
logo=$(sed -nE 's|.*src="https://raw.githubusercontent.com/dr460nf1r3/dragoneye/main/([^"]*)".*|\1|p' CHANGELOG.md)
passes "release: writes a logo that exists and is no link, because GitHub shows a link as text" \
	test -n "$logo" -a -f "$scripts/../$logo" -a ! -L "$scripts/../$logo"
prints "release: writes the link to the documentation" "https://dr460nf1r3.github.io/dragoneye/" cat CHANGELOG.md
passes "release: keeps the logo out of the section of a version" \
	test "$("$scripts/changelog-section.sh" CHANGELOG.md 0.2.0 | grep --count "^<")" = 0
sed -i "s/0\.2\.2/0.2.3/" app/build.gradle.kts
sed -i "s/^## \[0.2.2\].*/## [0.2.3] - 2026-12-28\n\n- Written by hand\n\n&/" CHANGELOG.md
git commit --quiet --all -m "docs: write the changelog of the next version"
prepared=$(git rev-parse HEAD)
passes "release: accepts a section that is written by hand" "$scripts/release.sh" 0.2.3
prints "release: keeps the section that is written by hand" "- Written by hand" \
	"$scripts/changelog-section.sh" CHANGELOG.md 0.2.3
passes "release: tags the commit that has the version and its section" \
	test "$(git rev-parse "0.2.3^{commit}")" = "$prepared"
git commit --quiet --allow-empty -m "a message that git-cliff cannot read"
refuses "release: refuses a version without a changelog" "has no section for 0.2.4" "$scripts/release.sh" 0.2.4
passes "release: makes no tag without a changelog" test -z "$(git tag --list 0.2.4)"
git checkout --quiet .
git switch --quiet -c other
refuses "release: refuses another branch" "run it on main" "$scripts/release.sh" 0.3.0
