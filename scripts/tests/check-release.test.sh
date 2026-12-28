#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

fingerprint=$(printf 'a%.0s' {1..64})
protected='{"protection_rules": [{"type": "required_reviewers", "reviewers": [{"type": "User"}]}]}'

# tagged <version> <tag> makes a repository that is ready for a release.
tagged() {
	new_repository "$1"
	echo "$fingerprint" | tee .github/signing-certificate.sha256 >.github/fdroid-certificate.sha256
	printf '## [%s] - 2026-12-27\n\n- New\n' "$1" >CHANGELOG.md
	git add .
	git commit --quiet -m "chore(release): $1"
	git tag -a "$2" -m "$2"
	git update-ref refs/remotes/origin/main main
	echo "$protected" >"$work/environment.json"
}
check_release() { "$scripts/check-release.sh" "$1" "$work/environment.json"; }

tagged 1.2.3 1.2.3
passes "check-release: accepts a complete release" check_release 1.2.3

tagged 1.2.3 1.2.4
refuses "check-release: refuses a tag that is not the version" "versionName is 1.2.3" check_release 1.2.4

tagged 1.2.3 1.2.3
git commit --quiet --allow-empty -m "feat: not on main"
git tag -f -a 1.2.3 -m moved >/dev/null
refuses "check-release: refuses a tag that is not on main" "not on main" check_release 1.2.3

tagged 1.2.3 1.2.3
git commit --quiet --allow-empty -m "feat: later"
refuses "check-release: refuses another commit than the tag" "is not the commit of the tag" check_release 1.2.3

tagged 1.2.3 1.2.3
rm .github/signing-certificate.sha256
refuses "check-release: refuses a missing fingerprint" "does not exist" check_release 1.2.3
echo "AA:BB" >.github/signing-certificate.sha256
refuses "check-release: refuses a fingerprint in another format" "64 lowercase" check_release 1.2.3

tagged 1.2.3 1.2.3
rm .github/fdroid-certificate.sha256
refuses "check-release: refuses a missing fingerprint of the F-Droid repository" "fdroid-certificate.sha256 does not exist" \
	check_release 1.2.3

tagged 1.2.3 1.2.3
rm CHANGELOG.md
refuses "check-release: refuses a version without a changelog" "has no section for 1.2.3" check_release 1.2.3

tagged 1.2.3 1.2.3
echo '{"protection_rules": []}' >"$work/environment.json"
refuses "check-release: refuses an environment without an approval" "no required reviewer" check_release 1.2.3
