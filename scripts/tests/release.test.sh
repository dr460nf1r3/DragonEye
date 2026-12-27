#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# The sandbox has no flake to format the changelog with.
mkdir "$work/bin"
printf '#!/bin/sh\nexit 0\n' >"$work/bin/nix"
chmod +x "$work/bin/nix"
export PATH=$work/bin:$PATH

new_repository 0.1.0
passes "release: makes a tag" "$scripts/release.sh" 0.2.0
prints "release: writes the version" 'versionName = "0.2.0"' cat app/build.gradle.kts
prints "release: the tag is annotated and on the release commit" "chore(release): 0.2.0" git log -1 --format=%s 0.2.0
prints "release: the tag has a tag object" tag git cat-file -t 0.2.0
prints "release: the tag gives the text of the GitHub release" "Add the app" \
	git cliff --config "$scripts/../cliff.toml" --current --strip header
refuses "release: refuses a tag that exists" "exists already" "$scripts/release.sh" 0.2.0
refuses "release: refuses a minor number without room in versionCode" "below 100" "$scripts/release.sh" 0.100.0
refuses "release: refuses a patch number without room in versionCode" "below 100" "$scripts/release.sh" 0.2.100
refuses "release: refuses a version that Android would not install as an update" "not higher" "$scripts/release.sh" 0.1.9
git switch --quiet -c other
refuses "release: refuses another branch" "run it on main" "$scripts/release.sh" 0.3.0
