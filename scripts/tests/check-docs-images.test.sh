#!/usr/bin/env bash
# Runs check-docs-images.sh on a small book, once as it should be and once for each mistake.
set -euo pipefail

check=$(cd "$(dirname "$0")/.." && pwd)/check-docs-images.sh
root=$(mktemp -d)
trap 'rm -rf "$root"' EXIT
failed=0

new_book() {
	rm -rf "${root:?}/docs" "$root/feature"
	mkdir -p "$root/docs/src/images/alerts" "$root/feature/alerts/src/test/screenshots"
	echo "picture" >"$root/feature/alerts/src/test/screenshots/List.png"
	ln -s ../../../../feature/alerts/src/test/screenshots/List.png "$root/docs/src/images/alerts/list.png"
	echo "[Alerts](alerts.md)" >"$root/docs/src/SUMMARY.md"
	printf 'Text\n\n![Two alerts\nin a list](images/alerts/list.png)\n' >"$root/docs/src/alerts.md"
	echo "Text" >"$root/docs/src/relay.md"
	echo "relay.md # Runs on a server" >"$root/docs/pages-without-image"
}

# The output must contain the message, or the check failed for another reason.
expect() {
	local name=$1 status=$2 message=$3 output actual=0
	output=$(bash "$check" "$root" 2>&1) || actual=$?
	if [ "$actual" -eq "$status" ] && [[ $output == *"$message"* ]]; then
		echo "ok: $name"
	else
		printf 'FAILED: %s\n  expected status %s with "%s"\n  got status %s: %s\n' "$name" "$status" "$message" "$actual" "$output"
		failed=1
	fi
	new_book
}

page=$root/docs/src/alerts.md
image=$root/docs/src/images/alerts/list.png

new_book
expect "a correct book" 0 "docs images ok (images: 1,"

echo "Text" >"$page"
expect "a page without an image" 1 "no image: docs/src/alerts.md"

echo "Text" >"$root/docs/src/push.md"
expect "a new page without an image" 1 "no image: docs/src/push.md"

rm "$root/feature/alerts/src/test/screenshots/List.png"
expect "a reference image that was renamed" 1 "broken link: docs/src/alerts.md"

echo "![A list](images/alerts/lst.png)" >"$page"
expect "a wrong path" 1 "broken link: docs/src/alerts.md"

echo "![ ](images/alerts/list.png)" >"$page"
expect "an image without an alt text" 1 "no alt text: docs/src/alerts.md"

rm "$image" && echo "picture" >"$image"
expect "a copy of an image" 1 "not a reference image: docs/src/alerts.md"

echo "![A list][list]" >>"$page"
expect "an image in another notation" 1 "unknown notation: docs/src/alerts.md"

echo '<img src="images/alerts/list.png">' >>"$page"
expect "an image as HTML" 1 "unknown notation: docs/src/alerts.md"

echo "gone.md # Was deleted" >>"$root/docs/pages-without-image"
expect "an exception for a page that is gone" 1 "stale exception: docs/src/gone.md"

cp "$page" "$root/docs/src/relay.md"
expect "an exception for a page with an image" 1 "stale exception: docs/src/relay.md"

exit "$failed"
