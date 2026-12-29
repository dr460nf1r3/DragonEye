#!/usr/bin/env bash
# Runs check-docs-images.sh on a small site, once as it should be and once for each mistake.
set -euo pipefail

check=$(cd "$(dirname "$0")/.." && pwd)/check-docs-images.sh
root=$(mktemp -d)
trap 'rm -rf "$root"' EXIT
failed=0

new_site() {
	rm -rf "${root:?}/docs" "$root/feature"
	mkdir -p "$root/docs/src/content/docs/images/alerts" "$root/feature/alerts/src/test/screenshots"
	echo "picture" >"$root/feature/alerts/src/test/screenshots/List.png"
	ln -s ../../../../../../feature/alerts/src/test/screenshots/List.png "$root/docs/src/content/docs/images/alerts/list.png"
	echo 'export const sidebar = ["alerts", "relay"];' >"$root/docs/sidebar.mjs"
	printf 'Text\n\n![Two alerts\nin a list](images/alerts/list.png)\n' >"$root/docs/src/content/docs/alerts.md"
	echo "Text" >"$root/docs/src/content/docs/relay.md"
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
	new_site
}

page=$root/docs/src/content/docs/alerts.md
image=$root/docs/src/content/docs/images/alerts/list.png

new_site
expect "a correct site" 0 "docs images ok (images: 1,"

echo "Text" >"$page"
expect "a page without an image" 1 "no image: docs/src/content/docs/alerts.md"

echo "Text" >"$root/docs/src/content/docs/push.md"
expect "a new page without an image" 1 "no image: docs/src/content/docs/push.md"

echo 'export const sidebar = ["relay"];' >"$root/docs/sidebar.mjs"
expect "a page that the sidebar does not have" 1 "not in the sidebar: docs/src/content/docs/alerts.md"

rm "$root/feature/alerts/src/test/screenshots/List.png"
expect "a reference image that was renamed" 1 "broken link: docs/src/content/docs/alerts.md"

echo "![A list](images/alerts/lst.png)" >"$page"
expect "a wrong path" 1 "broken link: docs/src/content/docs/alerts.md"

echo "![ ](images/alerts/list.png)" >"$page"
expect "an image without an alt text" 1 "no alt text: docs/src/content/docs/alerts.md"

rm "$image" && echo "picture" >"$image"
expect "a copy of an image" 1 "not a reference image: docs/src/content/docs/alerts.md"

echo "![A list][list]" >>"$page"
expect "an image in another notation" 1 "unknown notation: docs/src/content/docs/alerts.md"

echo '<img src="images/alerts/list.png">' >>"$page"
expect "an image as HTML" 1 "unknown notation: docs/src/content/docs/alerts.md"

echo "gone.md # Was deleted" >>"$root/docs/pages-without-image"
expect "an exception for a page that is gone" 1 "stale exception: docs/src/content/docs/gone.md"

cp "$page" "$root/docs/src/content/docs/relay.md"
expect "an exception for a page with an image" 1 "stale exception: docs/src/content/docs/relay.md"

exit "$failed"
