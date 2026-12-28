#!/usr/bin/env bash
# Checks what Renovate may merge without a review: check-renovate.sh <repository>
# Section 7.5 of the specification has the reasons.
set -euo pipefail

cd "$1"
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT

fail() {
	echo "check-renovate: $*" >&2
	exit 1
}

rule() {
	jq --exit-status "$2" renovate.json >/dev/null || fail "$1"
}

rule "only one rule may have automerge: true, for minor and patch updates of the manager gradle" '
	(.automerge | not)
	and (.extends | all(test("automerge"; "i") | not))
	and ([.. | objects | select(.automerge?)] | length == 1)
	and ([.packageRules[] | select(.automerge)]
		| map([.matchManagers, .matchUpdateTypes]) == [[["gradle"], ["minor", "patch"]]])'
rule "vulnerabilityAlerts must have automerge: false, because these updates have no minimum age" \
	'.vulnerabilityAlerts.automerge == false'
rule "minimumReleaseAge must be some days, and only a rule for nix may change it" '
	(.minimumReleaseAge // "" | test("^[1-9][0-9]* days$"))
	and ([.packageRules[] | select(has("minimumReleaseAge")) | .matchManagers] | all(. == ["nix"]))'

catalog=gradle/libs.versions.toml
yq --input-format toml --output-format json . "$catalog" >"$work/catalog.json"
jq --exit-status 'has("plugins") | not' "$work/catalog.json" >/dev/null ||
	fail "$catalog must not have a table [plugins]. A plugin is a library gradle-* that build-logic uses"

# The names of the libraries that the build runs in a configuration for processors and linters.
grep --recursive --no-filename --only-matching --extended-regexp \
	'\b(ksp|detektPlugins|lintChecks)"?[(, ]+(library\("|libs\.)[A-Za-z0-9.-]+' \
	--include='*.kt' --include='*.kts' --exclude-dir=build . |
	sed -E 's/.*(library\("|libs\.)//; s/\./-/g' | sort --unique >"$work/processors"

# A library with the version of a plugin is one of them, because an update of the version updates both.
merged=$(jq --raw-output --rawfile processors "$work/processors" --slurpfile renovate renovate.json '
	def matches($patterns): . as $name
		| any($patterns[]; if endswith("*") then .[:-1] as $prefix | $name | startswith($prefix) else . == $name end);
	($renovate[0].packageRules | (map(.automerge == true) | index(true)) as $merge
		| [.[$merge + 1:][] | select(.automerge == false and (keys - ["description", "groupName", "groupSlug"])
			== ["automerge", "matchManagers", "matchPackageNames"]) | .matchPackageNames[]]) as $reviewed
	| ($processors | split("\n")) as $processors
	| (.libraries | to_entries) as $libraries
	| [$libraries[] | select((.key | startswith("gradle-")) or (.key | IN($processors[])))] as $build
	| ($build | map(.value.version.ref // empty)) as $versions
	| ($build + [$libraries[] | select(.value.version.ref? as $ref | $versions | index($ref))])
	| map(.value.module) | unique[] | select(matches($reviewed) | not)' "$work/catalog.json")
[ -z "$merged" ] || fail "Renovate would merge code that runs in the build without a review. Add it to the rule \
\"code that runs in the pipeline\" in renovate.json:
$merged"
echo "Renovate only merges libraries by itself"
