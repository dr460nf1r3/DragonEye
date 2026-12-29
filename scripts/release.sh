#!/usr/bin/env bash
set -euo pipefail

dry_run=0
if [ "${1:-}" = "--dry-run" ]; then
	dry_run=1
	shift
fi

scripts=$(cd "$(dirname "$0")" && pwd)
source "$scripts/release-lib.sh"

cd "$(git rev-parse --show-toplevel)"

current=$(app_version)

branch=$(git branch --show-current)
[ "$branch" = main ] || fail "run it on main, not on $branch"

if [ -n "$(git status --porcelain)" ]; then
	fail "the working tree is not clean"
fi

next=${1:-$(git cliff --bumped-version)}
next=${next#v}

[[ $next =~ ^[0-9]+\.[0-9]+\.[0-9]+$ ]] || fail "$next is not a MAJOR.MINOR.PATCH version"
[[ $next =~ ^[0-9]+\.[0-9]{1,2}\.[0-9]{1,2}$ ]] ||
	fail "$next has no versionCode, because its minor and patch numbers must be below 100"

if git rev-parse -q --verify "refs/tags/$next" >/dev/null; then
	fail "tag $next exists already, so there are no unreleased commits to release"
fi

# The first release can have the version that the app has from the beginning.
[ "$(printf '%s\n' "$current" "$next" | sort --version-sort | tail -n 1)" = "$next" ] ||
	fail "$next is not higher than $current, and Android installs an update only if its version is higher"

if [ "$dry_run" = 1 ]; then
	echo "Next version: $next"
	git cliff --unreleased --tag "$next" --strip header
	exit 0
fi

sed -i -E "s/^([[:space:]]*versionName = )\"[^\"]*\"$/\1\"$next\"/" "$version_file"
# A section can be written by hand before the release. The sections of the versions before also stay as they are.
if [ -z "$("$scripts/changelog-section.sh" CHANGELOG.md "$next" --or-nothing)" ]; then
	[ -f CHANGELOG.md ] || : >CHANGELOG.md
	git cliff --unreleased --tag "$next" --prepend CHANGELOG.md
	# The commit hook refuses the changelog as git-cliff writes it.
	nix fmt -- CHANGELOG.md
	"$scripts/changelog-section.sh" CHANGELOG.md "$next" >/dev/null
fi

git add "$version_file" CHANGELOG.md
if ! git diff --cached --quiet; then
	git commit -m "chore(release): $next"
fi
git tag -a "$next" -m "$next"

echo "Tagged $next on $(git rev-parse --short HEAD)."
echo "Push with: git push origin main $next"
