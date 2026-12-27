#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

apks=$work/apks foss=app/build/outputs/apk/foss/release/app-foss-release-unsigned.apk
unsigned_release "$apks"
"$scripts/apk-checksums.sh" "$apks" >"$work/sums"
sums=$(<"$work/sums")
(cd "$apks" && passes "apk-checksums: writes a list that sha256sum can read" sha256sum --check --strict "$work/sums")
passes "apk-checksums: has both flavors and the relay" test "$(wc -l <"$work/sums")" = 3
passes "apk-checksums: accepts the same files" "$scripts/apk-checksums.sh" "$apks" "$sums"
refuses "apk-checksums: refuses an empty list" "are not the files" "$scripts/apk-checksums.sh" "$apks" ""
refuses "apk-checksums: refuses a list without a flavor" "are not the files" \
	"$scripts/apk-checksums.sh" "$apks" "$(head -n 1 "$work/sums")"
echo changed >"$apks/$foss"
refuses "apk-checksums: refuses another APK" "are not the files" "$scripts/apk-checksums.sh" "$apks" "$sums"
unsigned_release "$apks"
echo changed >"$apks/relay/build/distributions/dragoneye-relay.tar.gz"
refuses "apk-checksums: refuses another relay" "are not the files" "$scripts/apk-checksums.sh" "$apks" "$sums"
rm "$apks/$foss"
refuses "apk-checksums: refuses a missing APK" "app-foss-release-unsigned.apk" "$scripts/apk-checksums.sh" "$apks"
