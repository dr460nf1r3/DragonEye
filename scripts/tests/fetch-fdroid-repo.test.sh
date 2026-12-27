#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# A curl that answers with a status, and writes down its arguments.
mkdir "$work/bin"
cat >"$work/bin/curl" <<'SH'
#!/bin/sh
printf '%s\n' "$@" >"$ASKED"
while [ "$1" != --output ]; do shift; done
echo "${ANSWER_BODY-archive}" >"$2"
printf %s "$ANSWER"
exit "${ANSWER_EXIT:-0}"
SH
chmod +x "$work/bin/curl"
export PATH=$work/bin:$PATH GITHUB_REPOSITORY=example/app ANSWER ASKED=$work/asked

fetch() {
	rm -rf -- "${work:?}/before"
	"$scripts/fetch-fdroid-repo.sh" "$work/before"
}

ANSWER=200
passes "fetch-fdroid-repo: gets the repository of the latest release" fetch
passes "fetch-fdroid-repo: keeps it under the name in the release" grep --quiet archive "$work/before/dragoneye-fdroid.tar.gz"
passes "fetch-fdroid-repo: asks for the latest release" grep --quiet --line-regexp --fixed-strings \
	https://github.com/example/app/releases/latest/download/dragoneye-fdroid.tar.gz "$ASKED"
ANSWER=404
prints "fetch-fdroid-repo: starts empty without a release" "::notice::" fetch
passes "fetch-fdroid-repo: does not keep the page of the error" test -z "$(ls -A "$work/before")"
for ANSWER in 403 500 503; do
	refuses "fetch-fdroid-repo: stops at the status $ANSWER" "answered with the status $ANSWER" fetch
done
ANSWER=000
ANSWER_EXIT=6 refuses "fetch-fdroid-repo: stops without a connection" "cannot be downloaded" fetch
