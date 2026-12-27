#!/usr/bin/env bash
# Checks the rules for the workflows that actionlint does not know: check-pipeline.sh <repository>
# Section 7.6 of the specification has the reasons.
set -euo pipefail

root=$1
work=$(mktemp -d)
trap 'rm -rf -- "${work:?}"' EXIT

fail() {
	echo "check-pipeline: $*" >&2
	exit 1
}

# rule <message> <jq filter> <JSON file> [jq arguments...]
rule() {
	jq --exit-status "${@:4}" "$2" "$3" >/dev/null || fail "$1"
}

read_workflow() {
	yq --output-format json . "$work/.github/workflows/$1.yml" >"$work/$1.json"
}

cp -r "$root/.github" "$work/.github"
chmod -R u+w "$work/.github"
cd "$work"
# git apply ignores a file that is not in the repository around it, so there must be none.
export GIT_CEILING_DIRECTORIES=${work%/*}
patch=.github/enable-triggers.patch
manual='.on == {workflow_dispatch: null}'
final='.on == {workflow_dispatch: null, pull_request: null,
	push: {branches: ["main"], tags: ["[0-9]+.[0-9]+.[0-9]+"]}}'

read_workflow docs
rule "docs.yml must start only manually" "$manual" docs.json

if git apply --check --reverse "$patch" 2>/dev/null; then
	echo "The triggers are on"
else
	read_workflow ci
	rule "ci.yml must start only manually, or have the complete $patch" "$manual" ci.json
	git apply "$patch" || fail "$patch does not fit ci.yml any more. Make the patch again"
	echo "The triggers are off, and the patch turns them on"
fi
read_workflow ci
rule "$patch must add the triggers of section 7.6 of the specification" "$final" ci.json
actionlint .github/workflows/*.yml || fail "actionlint refuses the workflows with the final triggers"

rule "only the job release may use an environment" \
	'[.jobs | to_entries[] | select(.value.environment) | [.key, .value.environment]] == [["release", "release"]]' ci.json
rule "the job release must run for a tag only" ".jobs.release.if == \"github.ref_type == 'tag'\"" ci.json
rule "the job release must need the job pipeline-result" '.jobs.release.needs == "pipeline-result"' ci.json
rule "only the job release may read secrets" 'del(.jobs.release) | tostring | test("\\bsecrets\\b") | not' ci.json
rule "the workflow must only have the permission contents: read" '.permissions == {contents: "read"}' ci.json
rule "only the job release may have a write permission" \
	'[.jobs | del(.release)[] | .permissions // {} | if type == "string" then . else .[] end] | all(. == "read")' ci.json
rule "the job pipeline-result must need all jobs except release" \
	'(.jobs["pipeline-result"].needs | sort) == (.jobs | del(.release, .["pipeline-result"]) | keys)' ci.json
rule "the job pipeline-result must run after a failed job" '.jobs["pipeline-result"].if == "always()"' ci.json

for file in .github/workflows/*.yml .github/actions/*/action.yml; do
	yq --output-format json . "$file" >uses.json
	rule "$file must pin each action to a commit" \
		'[.. | objects | .uses? | strings] | all(startswith("./") or test("@[0-9a-f]{40}$"))' uses.json
done

page=docs/src/development.md
documented=$(awk '/^#/ { inside = /^### Jobs$/ } inside && /^\| `/ { print }' "$root/$page" | cut -d '`' -f 2 | sort)
names=$(jq --raw-output '.jobs[].name' ci.json | sort)
[ "$documented" = "$names" ] || {
	diff <(echo "$documented") <(echo "$names") >&2 || true
	fail "the table of jobs in $page must have the names of all jobs, because branch rules and Renovate use them"
}
echo "The pipeline obeys its rules"
