#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

apks=$work/apks
for flavor in full foss; do
	mkdir -p "$apks/$flavor/release"
	echo "$flavor" >"$apks/$flavor/release/app-$flavor-release-unsigned.apk"
done
"$scripts/apk-checksums.sh" "$apks" >"$work/sums"
sums=$(<"$work/sums")
(cd "$apks" && passes "apk-checksums: writes a list that sha256sum can read" sha256sum --check --strict "$work/sums")
passes "apk-checksums: has both flavors" test "$(wc -l <"$work/sums")" = 2
passes "apk-checksums: accepts the same APKs" "$scripts/apk-checksums.sh" "$apks" "$sums"
refuses "apk-checksums: refuses an empty list" "are not the APKs" "$scripts/apk-checksums.sh" "$apks" ""
refuses "apk-checksums: refuses a list without a flavor" "are not the APKs" \
	"$scripts/apk-checksums.sh" "$apks" "$(head -n 1 "$work/sums")"
echo changed >"$apks/foss/release/app-foss-release-unsigned.apk"
refuses "apk-checksums: refuses another APK" "are not the APKs" "$scripts/apk-checksums.sh" "$apks" "$sums"
rm "$apks/foss/release/app-foss-release-unsigned.apk"
refuses "apk-checksums: refuses a missing APK" "app-foss-release-unsigned.apk" "$scripts/apk-checksums.sh" "$apks"
