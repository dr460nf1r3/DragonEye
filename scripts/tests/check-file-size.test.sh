#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

tree=$work/tree allow=$work/tree/.file-size-allow
check() { "$scripts/check-file-size.sh" "$tree"; }
# lines <number> <file> makes a file with this number of lines.
lines() {
	mkdir -p "$(dirname "$tree/$2")"
	yes line | head -n "$1" >"$tree/$2" || true
}
rm_file() { rm "$tree/$1"; }

mkdir "$tree"
prints "check-file-size: accepts a tree without a source file" "0 exceptions left" check
lines 400 app/src/Main.kt
prints "check-file-size: accepts 400 lines without an allow list" "file sizes ok" check
for file in app/src/deep/er/Long.kt settings.gradle.kts scripts/tests/long.sh nix/long.nix; do
	lines 401 "$file"
	refuses "check-file-size: refuses 401 lines in $file" "too long: $file has 401 lines (limit 400)" check
	rm_file "$file"
done

lines 401 feature/build/generated/Long.kt
lines 401 build/Long.kt
lines 401 docs/spec.md
head -c 100000 /dev/urandom >"$tree/app/image.png"
passes "check-file-size: ignores the output of a build, documents and binary files" check

lines 401 app/src/Old.kt
printf '# Still being split.\n\napp/src/Old.kt # A comment with its reason\n' >"$allow"
prints "check-file-size: accepts a long file of the allow list" "1 exceptions left" check
printf app/src/Old.kt >"$allow"
passes "check-file-size: reads a last line without a newline" check
lines 401 app/src/Older.kt
refuses "check-file-size: refuses a long file next to the allowed one" "too long: app/src/Older.kt" check
rm_file app/src/Older.kt

lines 400 app/src/Old.kt
refuses "check-file-size: refuses an exception for a file that is short enough" \
	"stale exception: app/src/Old.kt has 400 lines now" check
rm_file app/src/Old.kt
refuses "check-file-size: refuses an exception for a deleted file" "stale exception: app/src/Old.kt does not exist" check
