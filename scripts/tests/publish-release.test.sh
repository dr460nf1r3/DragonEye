#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# A gh that answers with the commit of the tag on GitHub, and writes down which release it would create.
mkdir "$work/bin"
cat >"$work/bin/gh" <<'SH'
#!/bin/sh
case $1 in
api) echo "$TAG_COMMIT" ;;
release) printf '%s\n' "$@" >"$CREATED" ;;
esac
SH
chmod +x "$work/bin/gh"
export PATH=$work/bin:$PATH GITHUB_REPOSITORY=example/app TAG_COMMIT SIGNED_CHECKSUMS CREATED=$work/created

ready() {
	new_repository 1.2.3
	printf '## [1.2.3] - 2026-12-27\n\n- A new screen\n\n## [1.2.2] - 2026-12-26\n\n- Older\n' >CHANGELOG.md
	git add .
	git commit --quiet -m "feat: a new screen"
	git tag -a 1.2.3 -m 1.2.3
	TAG_COMMIT=$(git rev-parse HEAD)
	mkdir signed
	echo full >signed/dragoneye-1.2.3-full.apk
	echo foss >signed/dragoneye-1.2.3-foss.apk
	echo wear >signed/dragoneye-1.2.3-wear.apk
	echo relay >signed/dragoneye-relay-1.2.3.tar.gz
	(cd signed && sha256sum -- * >SHA256SUMS)
	SIGNED_CHECKSUMS=$(<signed/SHA256SUMS)
	echo repository >signed/dragoneye-fdroid.tar.gz
	(cd signed && sha256sum -- *.apk *.gz >SHA256SUMS)
	rm -f "$CREATED"
}
publish() { "$scripts/publish-release.sh" 1.2.3 signed; }
no_release() { [ ! -e "$CREATED" ]; }

ready
passes "publish-release: creates the release" publish
for text in 1.2.3 --verify-tag signed/dragoneye-1.2.3-full.apk signed/dragoneye-1.2.3-foss.apk signed/dragoneye-1.2.3-wear.apk \
	signed/dragoneye-relay-1.2.3.tar.gz signed/dragoneye-fdroid.tar.gz signed/SHA256SUMS; do
	passes "publish-release: gives $text to GitHub" grep --quiet --line-regexp --fixed-strings -e "$text" "$CREATED"
done
passes "publish-release: gives the changelog of the version to GitHub" \
	diff <(echo "- A new screen") <(sed '1,/^--notes$/d' "$CREATED")

ready
echo more >signed/other.apk
refuses "publish-release: refuses another file" "must have exactly" publish
ready
rm signed/dragoneye-1.2.3-foss.apk
refuses "publish-release: refuses a missing file" "must have exactly" publish
ready
rm signed/dragoneye-1.2.3-wear.apk
refuses "publish-release: refuses a release without the watch app" "must have exactly" publish
ready
rm signed/dragoneye-relay-1.2.3.tar.gz
refuses "publish-release: refuses a release without the relay" "must have exactly" publish
ready
echo changed >signed/dragoneye-1.2.3-foss.apk
refuses "publish-release: refuses an APK that changed after the signing" "SHA256SUMS" publish
ready
echo changed >signed/dragoneye-1.2.3-foss.apk
(cd signed && sha256sum -- *.apk *.gz >SHA256SUMS)
refuses "publish-release: refuses an APK that changed together with its checksum" "not the files that sign-release.sh made" publish
ready
rm signed/dragoneye-fdroid.tar.gz
refuses "publish-release: refuses a release without the F-Droid repository" "must have exactly" publish
ready
TAG_COMMIT=$(git rev-parse HEAD~1)
refuses "publish-release: refuses a tag that moved" "is not the commit" publish
ready
echo "# Changelog" >CHANGELOG.md
refuses "publish-release: refuses a version without a changelog" "has no section for 1.2.3" publish
passes "publish-release: creates no release after a failure" no_release
