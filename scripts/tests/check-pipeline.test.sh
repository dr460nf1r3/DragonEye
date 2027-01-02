#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

ci=.github/workflows/ci.yml
docs=.github/workflows/docs.yml
patch=.github/enable-triggers.patch
no_defect='$ a # a comment'

# The tests describe the way from the manual start to the triggers, so each copy starts with the manual start.
prepare_copy() {
	cd "$work/copy" || return
	if GIT_CEILING_DIRECTORIES=$work git apply --check --reverse "$patch" 2>/dev/null; then
		GIT_CEILING_DIRECTORIES=$work git apply --reverse "$patch" || return
	fi
	cd "$OLDPWD" || return
}
changed() { defect "$1" "$2" .github docs/src/content/docs scripts; }
# broken <file> <sed expression> gives the check a copy of the repository with one defect.
broken() {
	changed "$@" || return
	"$scripts/check-pipeline.sh" "$work/copy"
}
# switched_on [sed expression] applies the change of the owner to a copy, and then a defect in ci.yml.
switched_on() {
	changed "$docs" "$no_defect" || return
	(cd "$work/copy" && GIT_CEILING_DIRECTORIES=$work git apply "$patch") || return
	[ $# = 0 ] || sed --in-place "$1" "$work/copy/$ci"
	"$scripts/check-pipeline.sh" "$work/copy"
}
# added <file> gives the check a new file, with the content of docs.yml.
added() {
	changed "$docs" "$no_defect" || return
	mkdir -p "$work/copy/$(dirname "$1")"
	cp "$work/copy/$docs" "$work/copy/$1"
	"$scripts/check-pipeline.sh" "$work/copy"
}
# in_sign <sed command> changes the job that has the keys, and in_release the one that publishes.
in_sign() { broken "$ci" "/^  sign:/,/^  release:/ $1"; }
in_release() { broken "$ci" "/^  release:/,/^  relay-image:/ $1"; }
in_relay_image() { broken "$ci" "/^  relay-image:/,/^  relay-cache:/ $1"; }
in_relay_cache() { broken "$ci" "/^  relay-cache:/,/^  website:/ $1"; }
in_end_to_end() { broken "$ci" "/^  end-to-end:/,/^  pipeline-result:/ $1"; }
in_website() { broken "$ci" "/^  website:/,\$ $1"; }

passes "check-pipeline: accepts the workflows" "$scripts/check-pipeline.sh" "$scripts/.."
prints "check-pipeline: accepts the workflows after the switch" "The triggers are on" switched_on
refuses "check-pipeline: refuses a defect after the switch" "may read secrets" \
	switched_on "s/run: nix run .#stack-test/&\n        env:\n          KEY: \${{ secrets.DRAGONEYE_KEYSTORE }}/"

refuses "check-pipeline: refuses an early trigger" "ci.yml must start only manually" \
	broken "$ci" 's/^  workflow_dispatch:/&\n  push:/'
refuses "check-pipeline: refuses an early trigger of the documentation" "docs.yml must start only manually" \
	broken "$docs" 's/^  workflow_dispatch:/&\n  push:/'
refuses "check-pipeline: refuses a patch with another trigger" "must add the triggers" \
	broken "$patch" 's/pull_request:/pull_request_target:/'
refuses "check-pipeline: refuses a patch that does not fit" "Make the patch again" \
	broken "$ci" 's/^name: Pipeline/name: Other/'
refuses "check-pipeline: refuses a patch that changes a second file" "must only change the triggers" \
	broken "$patch" '$ a --- /dev/null\n+++ b/.github/dependabot.yml\n@@ -0,0 +1 @@\n+version: 2'
refuses "check-pipeline: refuses a patch that changes more than the triggers" "must only change the triggers" \
	broken "$patch" 's/^ name: Pipeline/-name: Pipeline\n+name: Other/'

refuses "check-pipeline: refuses an unknown workflow" "is not a known file" added .github/workflows/new.yml
refuses "check-pipeline: refuses an unknown workflow with the other extension" "is not a known file" \
	added .github/workflows/new.yaml
refuses "check-pipeline: refuses another address in the Gradle init script" "may only name the mirror" \
	broken .github/actions/gradle-cache/maven-central-mirror.init.gradle.kts \
	's#maven-central.storage-download.googleapis.com#mirror.example.org#'
refuses "check-pipeline: refuses an unknown composite action" "is not a known file" added .github/actions/new/action.yml
refuses "check-pipeline: refuses a local action in another place" "pin each action" \
	broken "$docs" 's|\./.github/actions/setup-nix|./dev/setup-nix|'

for file in "$docs" .github/actions/gradle-cache/action.yml; do
	refuses "check-pipeline: refuses a secret in $file" "may read secrets" \
		broken "$file" "s/^name: .*/name: \${{ SECRETS['KEY'] }}/"
done
refuses "check-pipeline: refuses a secret in another job" "may read secrets" \
	broken "$ci" "s/run: nix run .#stack-test/&\n        env:\n          KEY: \${{ secrets.DRAGONEYE_KEYSTORE }}/"
refuses "check-pipeline: refuses a secret in another step of the release" "must not name a secret" \
	in_release "s/^          GH_TOKEN: .*/          GH_TOKEN: \${{ secrets.OTHER }}/"
refuses "check-pipeline: refuses the environment in another job" "may use an environment" \
	broken "$ci" 's/^    name: Release build/&\n    environment: release\n    permissions:\n      contents: read/'

refuses "check-pipeline: refuses more permissions for a workflow" "only have the permission contents: read" \
	broken "$docs" 's/^  contents: read/  contents: write/'
refuses "check-pipeline: refuses a write permission in another job" "the permissions of the jobs" \
	broken "$ci" 's/^    name: Release build/&\n    permissions: write-all/'
refuses "check-pipeline: refuses a read permission without a reason" "the permissions of the jobs" \
	broken "$ci" 's/^    name: Release build/&\n    permissions:\n      issues: read/'
refuses "check-pipeline: refuses a permission of a job in the docs" "the permissions of the jobs" \
	broken "$docs" 's/^    name: Build the website/&\n    permissions:\n      contents: write/'
refuses "check-pipeline: refuses another environment for the website" "it must be github-pages" \
	broken "$docs" 's/^      name: github-pages/      name: website/'
refuses "check-pipeline: refuses the environment with the keys for the website" "because it has the signing keys" \
	broken "$docs" 's/^      name: github-pages/      name: release/'
refuses "check-pipeline: refuses an environment in the job that builds the website" "it must be github-pages" \
	broken "$docs" 's/^    name: Build the website/&\n    environment:\n      name: github-pages/'
refuses "check-pipeline: refuses a second step in the job that deploys" "may only deploy" \
	broken "$docs" '$ a \      - run: echo more'
refuses "check-pipeline: refuses to stop a website in the middle" "must wait for the one before" \
	broken "$docs" 's/^  cancel-in-progress: .*/  cancel-in-progress: true/'
refuses "check-pipeline: refuses a website that does not wait for the release" "is not defined in object" \
	in_website 's/^    needs: .*/    needs: release-build/'
refuses "check-pipeline: refuses a website of a branch" "after the job release" \
	in_website 's/^    if: .*/    if: always()/'
refuses "check-pipeline: refuses to give the secrets to the website" "must not name a secret" \
	in_website 's/^    needs: .*/&\n    secrets: inherit/'
refuses "check-pipeline: refuses another job that deploys the website" "the permissions of the jobs" \
	broken "$ci" 's/^    name: Release build/&\n    permissions:\n      pages: write/'
refuses "check-pipeline: refuses more permissions for the release" "the permissions of the jobs" \
	in_release 's/^      id-token: write.*/&\n      packages: write/'

refuses "check-pipeline: refuses an action without a commit" "pin each action" \
	broken "$ci" 's/@[0-9a-f]\{40\}/@v7/'
for file in "$ci" "$docs"; do
	refuses "check-pipeline: refuses a checkout that keeps the token in $file" "persist-credentials: false" \
		broken "$file" '0,/persist-credentials: false/ s//clean: true/'
done
refuses "check-pipeline: refuses an expression in a shell script" "through env" \
	broken "$ci" "s/run: nix run .#stack-test/& \${{ github.ref_name }}/"
refuses "check-pipeline: refuses a trace in a workflow" "must not trace" \
	broken "$ci" 's/run: nix run .#stack-test/run: set -x; nix run .#stack-test/'
refuses "check-pipeline: refuses a trace in a script" "must not trace" \
	broken scripts/sign-release.sh 's/^set -euo pipefail/set -euxo pipefail/'

for file in 'app/build/outputs/apk' 'wear/app/build/outputs/apk' 'relay/build/distributions'; do
	refuses "check-pipeline: refuses a release build that does not give away $file" "must upload the files of a release" \
		broken "$ci" "\\|^            $file|d"
done
refuses "check-pipeline: refuses to keep no R8 mapping of the watch app" "must upload the files of a release" \
	broken "$ci" '\|^            wear/app/build/outputs/mapping|d'

hidden="must not have continue-on-error"
refuses "check-pipeline: refuses a job whose failure counts as a success" "$hidden" \
	broken "$ci" 's/^    name: Gradle check/&\n    continue-on-error: true/'
refuses "check-pipeline: refuses a step whose failure counts as a success" "$hidden" \
	broken "$ci" 's/^      - name: Integration tests/&\n        continue-on-error: true/'
refuses "check-pipeline: refuses such a step in the documentation" "$hidden" \
	broken "$docs" '0,/^      - name: .*/ s//&\n        continue-on-error: true/'
refuses "check-pipeline: refuses such a step in a composite action" "$hidden" \
	broken .github/actions/setup-nix/action.yml '0,/^    - / s//    - continue-on-error: true\n      /'
for condition in 'failure()' 'always() \&\& cancelled()'; do
	refuses "check-pipeline: refuses a check that only runs with $condition" "may only upload" \
		broken "$ci" "s/^      - name: Smoke test/&\n        if: $condition/"
done
refuses "check-pipeline: refuses a result that is only read after a failure" "may only upload" \
	broken "$ci" 's/^      - name: Check the result of each job/&\n        if: failure()/'

refuses "check-pipeline: refuses a manual run that a pull request can stop" "a manual start must have its own group" \
	broken "$ci" "s/^  group: .*/  group: pipeline-\${{ github.ref }}/"
refuses "check-pipeline: refuses to stop a release" "stop a release" \
	broken "$ci" 's/^  cancel-in-progress: .*/  cancel-in-progress: true/'
refuses "check-pipeline: refuses a release without a tag" "for a tag only" \
	in_release "s/^    if: .*/    if: github.ref_type == 'branch'/"
refuses "check-pipeline: refuses a release for a manual start on a branch" "for a tag only" \
	in_release "s/^    if: .*/& || github.event_name == 'workflow_dispatch'/"
refuses "check-pipeline: refuses the keys without a tag" "for a tag only" \
	in_sign "s/^    if: .*/    if: github.ref_type == 'branch'/"
refuses "check-pipeline: refuses the keys for a manual start on a branch" "for a tag only" \
	in_sign "s/^    if: .*/& || github.event_name == 'workflow_dispatch'/"
refuses "check-pipeline: refuses a website for a manual start on a branch" "after the job release" \
	in_website "s/^    if: .*/& || github.event_name == 'workflow_dispatch'/"
for condition in "github.ref_type != 'tag'" "github.ref_type == 'tag' || github.ref == 'refs\/heads\/main'" "github.event_name != 'pull_request'" "always()"; do
	refuses "check-pipeline: refuses the emulator with the condition $condition" "must run for each event except a tag, also after the skipped job" \
		in_end_to_end "s/^    if: .*/    if: $condition/"
done
refuses "check-pipeline: refuses a result that does not know the event" "must give the ref and the event" \
	broken "$ci" 's/ "[$]GITHUB_EVENT_NAME"//'
refuses "check-pipeline: refuses a release without the result" "is not defined in object" \
	in_sign 's/^    needs: .*/    needs: [release-build]/'
refuses "check-pipeline: refuses the shared setup in the release" "may only have the steps" \
	in_sign 's|uses: cachix/install-nix-action@.*|uses: ./.github/actions/setup-nix|'
refuses "check-pipeline: refuses a cache in the release" "may only have the steps" \
	in_sign "s|uses: actions/download-artifact@|uses: actions/cache@$(printf 'a%.0s' {1..40})\n      - &|"
refuses "check-pipeline: refuses the settings of the flake in the release" "may only have the steps" \
	in_sign 's/nix develop .#release/nix develop --accept-flake-config .#release/'
refuses "check-pipeline: refuses the shell with all tools in the release" "may only have the steps" \
	in_sign 's/nix develop .#release/nix develop .#ci/'
refuses "check-pipeline: refuses to continue after a failed step of the release" "must not have continue-on-error" \
	in_release 's/^      - name: Attest.*/&\n        continue-on-error: true/'
refuses "check-pipeline: refuses another binary cache in the release" "without a binary cache" \
	in_sign 's/^          set_as_trusted_user: .*/&\n          extra_nix_config: extra-substituters = https:\/\/example.org/'
refuses "check-pipeline: refuses a trusted user in the release" "without a binary cache" \
	in_sign 's/set_as_trusted_user: false/set_as_trusted_user: true/'
refuses "check-pipeline: refuses settings of Nix for the whole release" "environment variables" \
	in_sign 's/^    environment: release/&\n    env:\n      NIX_CONFIG: accept-flake-config = true/'
refuses "check-pipeline: refuses environment variables for the whole workflow" "environment variables" \
	broken "$ci" 's/^jobs:/env:\n  NIX_CONFIG: accept-flake-config = true\n&/'
refuses "check-pipeline: refuses the token in another step of the release" "must not read the token" \
	in_sign "s/^          DRAGONEYE_KEYSTORE: .*/&\n          GH_TOKEN: \${{ github.token }}/"
refuses "check-pipeline: refuses the key of the APKs in the F-Droid step" "its own key only" \
	in_sign "s/secrets.DRAGONEYE_FDROID_KEYSTORE }}/secrets.DRAGONEYE_KEYSTORE }}/"
refuses "check-pipeline: refuses the key of the repository in another step" "must not name a secret" \
	in_release "s/^          SIGNED_CHECKSUMS: .*/          KEY: \${{ secrets.DRAGONEYE_FDROID_KEYSTORE }}/"
refuses "check-pipeline: refuses a release without the checksums of the signing step" "checksums of the job sign" \
	in_release 's/^          SIGNED_CHECKSUMS: .*/          SIGNED_CHECKSUMS: ""/'
refuses "check-pipeline: refuses APKs without the checksums of the build" "checksums of the job release-build" \
	in_sign 's/^          APK_CHECKSUMS: .*/          APK_CHECKSUMS: ""/'
refuses "check-pipeline: refuses an attestation of other files" "attest each file" \
	in_release 's|subject-path: .*|subject-path: signed/*.apk|'

split="must only have the permission contents: read, because it has the signing keys"
for permission in 'contents: write' 'id-token: write' 'attestations: write'; do
	refuses "check-pipeline: refuses the permission $permission next to the keys" "$split" \
		in_sign "s/^      contents: .*/      $permission/"
done
refuses "check-pipeline: refuses all permissions next to the keys" "$split" \
	in_sign '{ s/^    permissions:$/    permissions: write-all/; /^      contents: read$/d }'
refuses "check-pipeline: refuses permissions next to the keys that the job does not name" "$split" \
	in_sign '{ /^    permissions:$/d; /^      contents: read$/d }'
refuses "check-pipeline: refuses the environment with the keys in the job that publishes" "$split" \
	in_release 's/^    if: .*/&\n    environment: release/'
refuses "check-pipeline: refuses another spelling of the environment" "$split" \
	in_release 's/^    if: .*/&\n    environment:\n      name: Release/'
refuses "check-pipeline: refuses all secrets in the job that publishes" "must not name a secret" \
	in_release "s/^          TAG: .*/          TAG: \${{ toJSON(secrets) }}/"
refuses "check-pipeline: refuses to publish without the signing" "is not defined in object" \
	in_release 's/^    needs: .*/    needs: release-build/'
refuses "check-pipeline: refuses to publish other files than the signed ones" "the artifact of the job sign" \
	in_release 's/^          name: signed-release/          name: unsigned-apks/'
refuses "check-pipeline: refuses an attestation before the check" "may only have the steps" \
	in_release 's/ --check-only//'
refuses "check-pipeline: refuses the check without the checksums" "checksums of the job sign" \
	in_release "s/^          FDROID_CHECKSUM: .*/          FDROID_CHECKSUM: ''/"
refuses "check-pipeline: refuses other checksums as the output of the signing" "give the checksums of its two steps" \
	in_sign 's/^      signed-checksums: .*/      signed-checksums: none/'
refuses "check-pipeline: refuses the token in another step of the job that publishes" "read the token" \
	in_release "s/^          name: signed-release/&\n          github-token: \${{ github.token }}/"

refuses "check-pipeline: refuses an image of a branch" "after the job release of a tag" \
	in_relay_image "s/^    if: .*/    if: github.ref_type == 'branch'/"
refuses "check-pipeline: refuses an image that does not wait for the release" "is not defined in object" \
	in_relay_image 's/^    needs: .*/    needs: sign/'
refuses "check-pipeline: refuses that the job of the image writes to the repository" "the permissions of the jobs" \
	in_relay_image 's/^      contents: read/      contents: write/'
refuses "check-pipeline: refuses the shared setup for the image" "may only have the steps" \
	in_relay_image 's|uses: cachix/install-nix-action@.*|uses: ./.github/actions/setup-nix|'
refuses "check-pipeline: refuses another binary cache for the image" "without a binary cache" \
	in_relay_image 's/^          set_as_trusted_user: .*/&\n          extra_nix_config: extra-substituters = https:\/\/example.org/'
refuses "check-pipeline: refuses the token in the step that builds the image" "that pushes may read the token" \
	in_relay_image "s/^      - name: Build the image.*/&\n        env:\n          GH_TOKEN: \${{ github.token }}/"
refuses "check-pipeline: refuses an attestation of another image" "attest the image that it pushed" \
	in_relay_image 's/^          subject-digest: .*/          subject-digest: sha256:0/'

refuses "check-pipeline: refuses to cache the relay of a branch" "the job relay-cache must run after the job release of a tag" \
	in_relay_cache "s/^    if: .*/    if: github.ref_type == 'branch'/"
refuses "check-pipeline: refuses to cache the relay before the release" "is not defined in object" \
	in_relay_cache 's/^    needs: .*/    needs: sign/'
refuses "check-pipeline: refuses to cache another package" "because the cache gets only the relay" \
	in_relay_cache 's/nix build .#relay /nix build .#checks.x86_64-linux.relay /'
refuses "check-pipeline: refuses another upload to the cache" "because the cache gets only the relay" \
	in_relay_cache 's/^      - name: Upload the relay/      - run: gradient cache upload dr460nf1r3 .\n&/'
refuses "check-pipeline: refuses the key of the cache in the step that builds the relay" "may read secrets" \
	in_relay_cache "s/^      - name: Build the relay/&\n        env:\n          KEY: \${{ secrets.GRADIENT_TOKEN }}/"
refuses "check-pipeline: refuses another key for the upload" "only get the key of the cache" \
	in_relay_cache 's/secrets.GRADIENT_TOKEN/secrets.DRAGONEYE_KEYSTORE/'
refuses "check-pipeline: refuses another server for the key of the cache" "only get the key of the cache" \
	in_relay_cache 's#https://public.gradient.ci#https://example.org#'
refuses "check-pipeline: refuses the environment with the signing keys for the cache" "each has its own" \
	in_relay_cache 's/^    environment: .*/    environment: release/'
refuses "check-pipeline: refuses another binary cache for the relay" "the job relay-cache must install Nix without" \
	in_relay_cache 's/^          set_as_trusted_user: .*/&\n          extra_nix_config: extra-substituters = https:\/\/example.org/'

refuses "check-pipeline: refuses flake checks that are not built" "must build all flake checks" \
	broken "$ci" 's/nix flake check --print-build-logs/nix flake check --no-build/'
refuses "check-pipeline: refuses a job that the result does not need" "need all jobs" \
	broken "$ci" 's/release-tag, gradle, stack-test/release-tag, stack-test/'
refuses "check-pipeline: refuses a new job name" "must have the names of all jobs" \
	broken "$ci" 's/name: Gradle check/name: Tests/'
refuses "check-pipeline: refuses a result that a failed job skips" "must run after a failed job" \
	broken "$ci" 's/^    if: always()/    if: success()/'
refuses "check-pipeline: refuses a workflow that GitHub does not accept" "actionlint refuses" \
	broken "$ci" 's/^    timeout-minutes: 90/    timeout: 90/'
