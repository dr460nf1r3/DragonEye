#!/usr/bin/env bash
# Section 9.3 of the specification: a page has an image, and each image is a link to a reference image.
set -euo pipefail
shopt -s globstar nullglob

cd "${1:-.}"
pages=docs/src/content/docs
exceptions=docs/pages-without-image
sidebar=docs/sidebar.mjs
image_link='!\[([^]]*)\]\(([^) ]+)\)'
failed=0
count=0

fail() {
	echo "$1"
	failed=1
}

exempt=()
while read -r line || [ -n "$line" ]; do
	line=${line%%#*}
	line=${line//[[:space:]]/}
	[ -n "$line" ] && exempt+=("$pages/$line")
done <"$exceptions"

is_exempt() {
	local page
	for page in "${exempt[@]}"; do
		[ "$page" = "$1" ] && return 0
	done
	return 1
}

check_image() {
	local page=$1 alt=$2 path=$3 file target
	file=$(dirname "$page")/$path
	count=$((count + 1))
	if [ -z "${alt//[[:space:]]/}" ]; then
		fail "no alt text: $page shows $path. Write what the image shows between the square brackets"
	fi
	if [ ! -f "$file" ]; then
		fail "broken link: $page shows $path, but there is no such file. Correct the path, or link $file to the recorded image again"
		return
	fi
	target=$(readlink "$file" || true)
	if [[ $target != */src/test/screenshots/*.png ]]; then
		fail "not a reference image: $page shows $path. Replace the file with a relative symbolic link to an image in src/test/screenshots/ of a module"
	fi
}

for page in "$pages"/**/*.md; do
	slug=$(basename "$page" .md)
	grep --quiet --fixed-strings "\"$slug\"" "$sidebar" ||
		fail "not in the sidebar: $page. Add \"$slug\" to $sidebar, because a reader cannot find the page otherwise"
	text=$(tr '\n' ' ' <"$page")
	before=$count
	while [[ $text =~ $image_link ]]; do
		image=${BASH_REMATCH[0]}
		check_image "$page" "${BASH_REMATCH[1]}" "${BASH_REMATCH[2]}"
		text=${text/"$image"/}
	done
	if [[ $text == *"!["* || $text == *"<img"* ]]; then
		fail "unknown notation: $page has an image that this check cannot read. Write it as ![alt text](images/page/name.png)"
	elif [ "$count" -eq "$before" ] && ! is_exempt "$page"; then
		fail "no image: $page. Add an image of the screen, or add the page with a reason to $exceptions if it has no screen"
	elif [ "$count" -gt "$before" ] && is_exempt "$page"; then
		fail "stale exception: $page has an image. Remove it from $exceptions"
	fi
done

for page in "${exempt[@]}"; do
	[ -f "$page" ] || fail "stale exception: $page does not exist. Remove it from $exceptions"
done

if [ "$failed" -eq 0 ]; then
	echo "docs images ok (images: $count, pages without one: ${#exempt[@]})"
fi
exit "$failed"
