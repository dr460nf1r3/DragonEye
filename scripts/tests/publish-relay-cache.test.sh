#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

hash=dzrbqfsfls8bgcccpfj6k2qvj9z27p3a
relay=/nix/store/$hash-dragoneye-relay-1.2.3

# Stands in for the server. It records what the script sends, and its cache can only pin what was uploaded.
mkdir "$work/bin"
echo "#!$BASH" >"$work/bin/gradient"
cat >>"$work/bin/gradient" <<'GRADIENT'
echo "$*" >>"$CALLS"
case "$1 $2 $3" in
"cache upload "*)
	[ -z "${REFUSE_UPLOAD-}" ] || {
		echo "the server refuses the key" >&2
		exit 1
	}
	;;
"cache nar pin") grep --quiet "^cache upload .*/$5-" "$CALLS" ;;
esac
GRADIENT
chmod +x "$work/bin/gradient"
export PATH=$work/bin:$PATH CALLS=$work/calls

publish() {
	: >"$CALLS"
	"$scripts/publish-relay-cache.sh" "$1" "$2" cache-of-the-test
}
sent_nothing() { [ ! -s "$CALLS" ]; }
calls() { cat "$CALLS"; }

new_repository 1.2.3
passes "publish-relay-cache: uploads the relay" publish 1.2.3 "$relay"
prints "publish-relay-cache: uploads the relay without the paths that it uses" \
	"cache upload --no-closure cache-of-the-test $relay" calls
prints "publish-relay-cache: protects the relay from the garbage collection" \
	"cache nar pin cache-of-the-test $hash" calls

refuses "publish-relay-cache: refuses a tag that is not the version" "is not the version" publish 1.2.4 "$relay"
passes "publish-relay-cache: sends nothing for a wrong tag" sent_nothing
for path in "/nix/store/$hash-source" "/nix/store/$hash-dragoneye-relay-1.2.2" "$relay.drv" "$relay /nix/store/$hash-source" ""; do
	refuses "publish-relay-cache: refuses the path '$path'" "is not the relay" publish 1.2.3 "$path"
	passes "publish-relay-cache: sends nothing for this path" sent_nothing
done
REFUSE_UPLOAD=1 refuses "publish-relay-cache: fails if the server refuses the relay" "the server refuses the key" publish 1.2.3 "$relay"
passes "publish-relay-cache: pins nothing after a refusal" bash -c "! grep --quiet pin \"\$CALLS\""
