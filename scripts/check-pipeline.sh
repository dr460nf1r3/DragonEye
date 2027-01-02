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

# rule <message> <jq filter> <JSON files...>
rule() {
	jq --exit-status "${@:2}" >/dev/null || fail "$1"
}

# read_yaml <file> writes the file to json/<file>.json.
read_yaml() {
	mkdir -p "json/${1%/*}"
	yq --output-format json . "$1" >"json/$1.json"
}

cp -r "$root/.github" "$work/.github"
chmod -R u+w "$work/.github"
cd "$work"
# git apply ignores a file that is not in the repository around it, so there must be none.
export GIT_CEILING_DIRECTORIES=${work%/*}
patch=.github/enable-triggers.patch
ci=json/.github/workflows/ci.yml.json
docs=json/.github/workflows/docs.yml.json
manual='.on == {workflow_dispatch: null}'
website='.on == {workflow_dispatch: null, workflow_call: null}'
final='.on == {workflow_dispatch: null, pull_request: null,
	push: {branches: ["main"], tags: ["[0-9]+.[0-9]+.[0-9]+"]}}'

if git apply --check --reverse "$patch" 2>/dev/null; then
	echo "The triggers are on"
else
	read_yaml .github/workflows/ci.yml
	rule "ci.yml must start only manually, or have the complete $patch" "$manual" "$ci"
	cp "$ci" before.json
	changed=$(git apply --numstat "$patch" | cut -f 3)
	git apply "$patch" || fail "$patch does not fit ci.yml any more. Make the patch again"
	read_yaml .github/workflows/ci.yml
	# The rules below thus also hold for the workflow before the patch.
	only_triggers="$patch must only change the triggers of ci.yml"
	[ "$changed" = .github/workflows/ci.yml ] || fail "$only_triggers"
	rule "$only_triggers" 'del(.on) == (input | del(.on))' "$ci" before.json
	echo "The triggers are off, and the patch turns them on"
fi

# A new file has rules of its own, so somebody has to add it here on purpose.
workflows=(.github/workflows/ci.yml .github/workflows/docs.yml)
actions=(.github/actions/gradle-cache/action.yml .github/actions/setup-nix/action.yml)
mirror=.github/actions/gradle-cache/maven-central-mirror.init.gradle.kts
unknown=$(find .github/workflows .github/actions ! -type d | grep --invert-match --line-regexp --fixed-strings \
	--file <(printf '%s\n' "${workflows[@]}" "${actions[@]}" "$mirror") || true)
[ -z "$unknown" ] || fail "$unknown is not a known file. Add it to scripts/check-pipeline.sh and check its rules"
# The init script decides where each job downloads its libraries from.
hosts=$(grep --only-matching --extended-regexp 'https?://[^"/]+' "$mirror" | sort --unique)
[ "$hosts" = https://maven-central.storage-download.googleapis.com ] ||
	fail "$mirror may only name the mirror of Maven Central that Google hosts"

for file in "${workflows[@]}" "${actions[@]}"; do
	read_yaml "$file"
	json=json/$file.json
	rule "$file must pin each action to a commit, or use an action of .github/actions" \
		'[del(.jobs.website.uses) | .. | objects | .uses? | strings]
		| all(test("^\\./\\.github/actions/(gradle-cache|setup-nix)$|^[^.].*@[0-9a-f]{40}$"))' "$json"
	rule "$file must have persist-credentials: false at each checkout, or the token stays in .git/config" \
		'[.. | objects | select(.uses? | strings | test("^actions/checkout@"; "i"))]
		| all(.with["persist-credentials"] == false)' "$json"
	rule "$file must give a value to a shell script through env, because an expression becomes a part of the script" \
		'[.. | objects | .run? | strings] | all(contains("{{") | not)' "$json"
	rule "$file must not have continue-on-error, because GitHub then reports success for a failure" \
		'[.. | objects | has("continue-on-error")] | any | not' "$json"
	# A step with always() still fails its job, but a check that waits for a failure never runs in a good job.
	rule "$file may only upload files in a step that runs after a failure, because its job passes without the step" \
		'[.. | objects | .steps? | arrays | .[] | select(.if? | strings | test("\\b(failure|cancelled) *\\("; "i"))]
		| all(.uses // "" | startswith("actions/upload-artifact@"))' "$json"
	# GitHub ignores the case of the name of an environment.
	rule "a job with the environment release must only have the permission contents: read, because it has the signing keys" \
		'[.jobs[]? | select(.environment | (objects | .name) // . | tostring | ascii_downcase == "release") | .permissions]
			| all(. == {contents: "read"})' "$json"
	rule "a job that can write must not name a secret" \
		'[.jobs[]? | select(.permissions | tostring | test("write"))] | tostring | test("\\bsecrets\\b"; "i") | not' "$json"
	rule "only the signing step, the F-Droid step and the step that uploads the relay may read secrets, and $file does it too" \
		'del(.jobs.sign.steps[]? | select(.run // "" | test("scripts/(sign-release|build-fdroid-repo)\\.sh")))
		| del(.jobs["relay-cache"].steps[]? | select(.run // "" | test("scripts/publish-relay-cache\\.sh")))
		| tostring | test("\\bsecrets\\b"; "i") | not' "$json"
done
for file in "${workflows[@]}"; do
	json=json/$file.json
	rule "$file must not have environment variables or defaults for all jobs" \
		'has("env") or has("defaults") | not' "$json"
	rule "$file must only have the permission contents: read" '.permissions == {contents: "read"}' "$json"
done
trace='\bset +-[a-z]*x|-o +xtrace|\bbash +-[a-z]*x'
! grep --recursive --line-number --extended-regexp "$trace" .github/workflows .github/actions "$root"/scripts/*.sh >&2 ||
	fail "a script of the pipeline must not trace its commands, because a trace prints secrets"

rule "docs.yml must start only manually, and after a release" "$website" "$docs"
rule "$patch must add the triggers of section 7.6 of the specification" "$final" "$ci"
actionlint .github/workflows/*.yml || fail "actionlint refuses the workflows with the final triggers"

rule "only the jobs sign and relay-cache may use an environment, and each has its own" \
	'[.jobs | to_entries[] | select(.value.environment) | [.key, .value.environment]] == [["sign", "release"], ["relay-cache", "relay-cache"]]' "$ci"
permissions='[.jobs | to_entries[] | select(.value | has("permissions")) | {key, value: .value.permissions}] | from_entries'
rule "the permissions of the jobs in ci.yml must be the ones in scripts/check-pipeline.sh" "$permissions == {
	\"release-tag\": {contents: \"read\", actions: \"read\"},
	website: {contents: \"read\", pages: \"write\", \"id-token\": \"write\"},
	sign: {contents: \"read\"},
	release: {contents: \"write\", \"id-token\": \"write\", attestations: \"write\"},
	\"relay-image\": {contents: \"read\", packages: \"write\", \"id-token\": \"write\", attestations: \"write\"},
	\"relay-cache\": {contents: \"read\"}}" "$ci"
rule "the permissions of the jobs in docs.yml must be the ones in scripts/check-pipeline.sh" "$permissions == {
	deploy: {pages: \"write\", \"id-token\": \"write\"}}" "$docs"
rule "only the job deploy of docs.yml may use an environment, and it must be github-pages" \
	'[.jobs | to_entries[] | select(.value.environment) | [.key, .value.environment.name]] == [["deploy", "github-pages"]]' "$docs"
rule "the job deploy may only deploy what the job build made" \
	'.jobs.deploy | .needs == "build" and ([.steps[] | .uses // .run | split("@")[0]] == ["actions/deploy-pages"])' "$docs"
rule "a newer website must wait for the one before" \
	'.concurrency == {group: "website", "cancel-in-progress": false}' "$docs"
rule "nothing may stop a release, and only a newer push may stop the run of a pull request" \
	".concurrency[\"cancel-in-progress\"] == \"\${{ github.event_name == 'pull_request' }}\"" "$ci"
rule "a manual start must have its own group, or a push to the branch stops its run" \
	".concurrency.group == \"pipeline-\${{ github.event_name }}-\${{ github.ref }}\"" "$ci"
rule "the tests must run for each event except a tag, whose commit is on main" \
	"[.jobs[\"flake-check\", \"gradle\", \"stack-test\"].if] | all(. == \"github.ref_type != 'tag'\")" "$ci"
rule "the job flake-check must build all flake checks, which include the image of the relay for each processor" \
	'.jobs["flake-check"].steps[-1].run == "nix flake check --print-build-logs"' "$ci"
rule "the job end-to-end must run for each event except a tag, also after the skipped job release-tag" \
	".jobs[\"end-to-end\"].if == \"github.ref_type != 'tag' && !failure() && !cancelled()\"" "$ci"
rule "the job release-build must run after the job release-tag for a tag, and after the job flake-check for each other event" \
	".jobs[\"release-build\"] | .needs == [\"flake-check\", \"release-tag\"]
		and .if == \"\${{ !failure() && !cancelled() }}\"" "$ci"

rule "the jobs sign and release must run for a tag only, and after the success of the jobs before" \
	"[.jobs[\"sign\", \"release\"].if] == [
		\"github.ref_type == 'tag' && !cancelled() && needs.pipeline-result.result == 'success' && needs.release-build.result == 'success'\",
		\"github.ref_type == 'tag' && !cancelled() && needs.sign.result == 'success'\"]" "$ci"
rule "the job sign must need the jobs pipeline-result and release-build" \
	'.jobs.sign.needs == ["pipeline-result", "release-build"]' "$ci"
rule "the jobs sign and release must not have environment variables, defaults or a container for all steps" \
	'[.jobs["sign", "release"] | has("env") or has("defaults") or has("container") or has("services")] | any | not' "$ci"
# A list of all steps also refuses a cache, the binary cache of the flake and an action that nobody has examined.
cat >steps.json <<'JSON'
[[
	{"uses": "actions/checkout"},
	{"uses": "cachix/install-nix-action"},
	{"uses": "actions/download-artifact"},
	{"run": "nix develop .#release -c true"},
	{"run": "nix develop .#release -c scripts/fetch-fdroid-repo.sh fdroid-before"},
	{"id": "sign", "run": "nix develop .#release -c scripts/sign-release.sh \"$TAG\" unsigned-apks signed"},
	{"id": "fdroid", "run": "nix develop .#release -c scripts/build-fdroid-repo.sh \"$TAG\" signed fdroid-before"},
	{"uses": "actions/upload-artifact"}
], [
	{"uses": "actions/checkout"},
	{"uses": "cachix/install-nix-action"},
	{"uses": "actions/download-artifact"},
	{"run": "nix develop .#release -c scripts/publish-release.sh \"$TAG\" signed --check-only"},
	{"uses": "actions/attest"},
	{"run": "nix develop .#release -c scripts/publish-release.sh \"$TAG\" signed"}
]]
JSON
rule "the jobs sign and release may only have the steps in scripts/check-pipeline.sh, because of their keys and permissions" \
	'[.jobs["sign", "release"] | [.steps[] | del(.name, .with, .env) | if .uses then .uses |= split("@")[0] else . end]]
		== input' "$ci" steps.json
rule "the jobs sign and release must install Nix without a binary cache, a trusted user or the token of the job" \
	'[.jobs["sign", "release"].steps[1].with] | all(. == {set_as_trusted_user: false, github_access_token: "none"})' "$ci"
rule "the signing step must get the checksums of the job release-build" \
	".jobs.sign.steps[5].env.APK_CHECKSUMS == \"\${{ needs.release-build.outputs.checksums }}\"" "$ci"
rule "the signing step and the F-Droid step must each get its own key only" \
	'[.jobs.sign.steps[5, 6] | [.env | tostring | scan("secrets[^ ]*")]] == [
		["secrets.DRAGONEYE_KEYSTORE", "secrets.DRAGONEYE_KEYSTORE_PASSWORD"],
		["secrets.DRAGONEYE_FDROID_KEYSTORE", "secrets.DRAGONEYE_FDROID_KEYSTORE_PASSWORD"]]' "$ci"
rule "the job sign must give the checksums of its two steps to the job release" \
	".jobs.sign.outputs == {\"signed-checksums\": \"\${{ steps.sign.outputs.files }}\",
		\"fdroid-checksum\": \"\${{ steps.fdroid.outputs.file }}\"}" "$ci"
rule "the job sign must not read the token" '.jobs.sign | tostring | test("github\\.token"; "i") | not' "$ci"
rule "only the last step of the job release may read the token" \
	'.jobs.release | del(.steps[-1]) | tostring | test("github\\.token"; "i") | not' "$ci"
rule "the job release must publish the artifact of the job sign" \
	'.jobs.release.steps[2].with == {name: "signed-release", path: "signed"}
		and .jobs.sign.steps[-1].with == {name: "signed-release", path: "signed/", "if-no-files-found": "error"}' "$ci"
rule "the check and the last step of the job release must get the checksums of the job sign" \
	"[.jobs.release.steps[3, 5].env | .SIGNED_CHECKSUMS, .FDROID_CHECKSUM] == ([range(2)
		| \"\${{ needs.sign.outputs.signed-checksums }}\", \"\${{ needs.sign.outputs.fdroid-checksum }}\"])" "$ci"
rule "the job release must attest each file that it publishes" \
	'.jobs.release.steps[4].with == {"subject-path": "signed/*"}' "$ci"

rule "the job relay-image must run after the job release of a tag" \
	".jobs[\"relay-image\"] | .needs == \"release\"
		and .if == \"github.ref_type == 'tag' && !cancelled() && needs.release.result == 'success'\"" "$ci"
rule "the job relay-image must not have environment variables, defaults or a container for all steps" \
	'.jobs["relay-image"] | has("env") or has("defaults") or has("container") or has("services") | not' "$ci"
cat >image-steps.json <<'JSON'
[
	{"uses": "actions/checkout"},
	{"uses": "cachix/install-nix-action"},
	{"run": "nix build .#relay-image-index --out-link relay-image --print-build-logs"},
	{"id": "push", "run": "nix develop .#release -c scripts/publish-relay-image.sh \"$TAG\" relay-image ghcr.io/dr460nf1r3/dragoneye-relay >>\"$GITHUB_OUTPUT\""},
	{"uses": "actions/attest"}
]
JSON
rule "the job relay-image may only have the steps in scripts/check-pipeline.sh, because of its permissions" \
	'[.jobs["relay-image"].steps[] | del(.name, .with, .env) | if .uses then .uses |= split("@")[0] else . end] == input' \
	"$ci" image-steps.json
rule "the job relay-image must install Nix without a binary cache, a trusted user or the token of the job" \
	'.jobs["relay-image"].steps[1].with == {set_as_trusted_user: false, github_access_token: "none"}' "$ci"
rule "only the step of the job relay-image that pushes may read the token" \
	'.jobs["relay-image"] | del(.steps[3]) | tostring | test("github\\.token"; "i") | not' "$ci"
rule "the job relay-image must attest the image that it pushed" \
	".jobs[\"relay-image\"].steps[4].with == {\"subject-name\": \"ghcr.io/dr460nf1r3/dragoneye-relay\",
		\"subject-digest\": \"\${{ steps.push.outputs.digest }}\"}" "$ci"

rule "the job relay-cache must run after the job release of a tag" \
	".jobs[\"relay-cache\"] | .needs == \"release\"
		and .if == \"github.ref_type == 'tag' && !cancelled() && needs.release.result == 'success'\"" "$ci"
rule "the job relay-cache must not have environment variables, defaults or a container for all steps" \
	'.jobs["relay-cache"] | has("env") or has("defaults") or has("container") or has("services") | not' "$ci"
cat >cache-steps.json <<'JSON'
[
	{"uses": "actions/checkout"},
	{"uses": "cachix/install-nix-action"},
	{"run": "nix build .#relay --out-link relay-package --print-build-logs"},
	{"run": "nix develop .#release -c true"},
	{"run": "nix develop .#release -c scripts/publish-relay-cache.sh \"$TAG\" \"$(readlink relay-package)\" dr460nf1r3"}
]
JSON
rule "the job relay-cache may only have the steps in scripts/check-pipeline.sh, because the cache gets only the relay" \
	'[.jobs["relay-cache"].steps[] | del(.name, .with, .env) | if .uses then .uses |= split("@")[0] else . end] == input' \
	"$ci" cache-steps.json
rule "the job relay-cache must install Nix without a binary cache, a trusted user or the token of the job" \
	'.jobs["relay-cache"].steps[1].with == {set_as_trusted_user: false, github_access_token: "none"}' "$ci"
rule "the step that uploads the relay must only get the key of the cache, and send it to the Gradient server" \
	".jobs[\"relay-cache\"].steps[4].env == {GRADIENT_SERVER: \"https://public.gradient.ci\",
		GRADIENT_TOKEN: \"\${{ secrets.GRADIENT_TOKEN }}\", TAG: \"\${{ github.ref_name }}\"}" "$ci"

rule "the job release-build must upload the files of a release and the R8 mapping of each APK" \
	'[.jobs["release-build"].steps[] | select(.uses // "" | startswith("actions/upload-artifact@"))
		| .with | [.name, (.path | split("\n") | map(select(. != ""))), .["if-no-files-found"]]] == [
		["unsigned-apks", ["app/build/outputs/apk/*/release/*-unsigned.apk",
			"wear/app/build/outputs/apk/release/app-release-unsigned.apk",
			"relay/build/distributions/dragoneye-relay.tar.gz"], "error"],
		["r8-mappings", ["app/build/outputs/mapping/*/mapping.txt",
			"wear/app/build/outputs/mapping/release/mapping.txt"], "error"]]' "$ci"

rule "the job website must publish docs.yml after the job release of a tag" \
	".jobs.website | del(.name, .permissions) == {needs: \"release\", if: \"github.ref_type == 'tag' && !cancelled() && needs.release.result == 'success'\",
		uses: \"./.github/workflows/docs.yml\"}" "$ci"
rule "the job pipeline-result must need all jobs except sign, release, relay-image, relay-cache and website" \
	'(.jobs["pipeline-result"].needs | sort) == (.jobs | del(.sign, .release, .["relay-image"], .["relay-cache"], .website, .["pipeline-result"]) | keys)' "$ci"
rule "the job pipeline-result must run after a failed job" '.jobs["pipeline-result"].if == "always()"' "$ci"
rule "the job pipeline-result must give the ref and the event to its script, which knows the jobs that may be skipped" \
	".jobs[\"pipeline-result\"].steps[-1].run
		== \"scripts/pipeline-result.sh \\\"\$GITHUB_REF\\\" \\\"\$GITHUB_EVENT_NAME\\\" <<<\\\"\$NEEDS\\\"\"" "$ci"

page=docs/src/content/docs/development.md
documented=$(awk '/^#/ { inside = /^### Jobs$/ } inside && /^\| `/ { print }' "$root/$page" | cut -d '`' -f 2 | sort)
names=$(jq --raw-output '.jobs[].name' "$ci" | sort)
[ "$documented" = "$names" ] || {
	diff <(echo "$documented") <(echo "$names") >&2 || true
	fail "the table of jobs in $page must have the names of all jobs, because branch rules and Renovate use them"
}
echo "The pipeline obeys its rules"
