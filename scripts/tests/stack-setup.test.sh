#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

mkdir "$work/bin" "$work/source"
echo "route: {}" >"$work/source/alertmanager.yml"
# An openssl whose random text and keys are new at each call, and an authelia that prints as the real one.
cat >"$work/bin/openssl" <<'SH2'
#!/bin/sh
echo . >>"$CALLS"
number=$(wc -l <"$CALLS")
case $1 in
rand) echo "random $number" ;;
genrsa) echo "key $number" >"$3" ;;
rsa) sed 's/^/public /' "$3" >"$6" ;;
esac
SH2
cat >"$work/bin/authelia" <<'SH2'
#!/bin/sh
echo "Digest: hash of $6"
SH2
cat >"$work/bin/gradle" <<'SH2'
#!/bin/sh
echo "gradle $*" >>"$BUILDS"
SH2
chmod +x "$work"/bin/*
export PATH=$work/bin:$PATH CALLS=$work/calls BUILDS=$work/builds
export DRAGONEYE_STATE=$work/state DRAGONEYE_DOMAIN=example.org DRAGONEYE_STACK_SRC=$work/source
export root=$work built_relay=relay/build DRAGONEYE_RELAY=$work/relay/build

# setup [command] sources the script as the command `stack` does.
setup() { bash -c 'set -euo pipefail; source "$1"; eval "${2:-:}"' - "$scripts/stack-setup.sh" "$@"; }
state_of() { (cd "$DRAGONEYE_STATE" && find . -type f -exec sha256sum {} + | sort); }
secrets=(authelia/jwt authelia/session authelia/storage authelia/hmac alertmanager/webhook-secret relay/access-token)
is_private() { [ "$(stat --format %a "$DRAGONEYE_STATE/$1")" = 600 ]; }

(umask 022 && prints "stack-setup: prints the addresses" "https://grafana.example.org:8443" setup)
for file in "${secrets[@]}" alertmanager/alertmanager.yml; do
	passes "stack-setup: only the owner can read $file" is_private "$file"
done
passes "stack-setup: has no secret two times" test -z "$(cd "$DRAGONEYE_STATE" && cat "${secrets[@]}" | sort | uniq --repeated)"
passes "stack-setup: gives Grafana the public part of the key" \
	diff <(sed 's/^/public /' "$DRAGONEYE_STATE/authelia/oidc.key") "$DRAGONEYE_STATE/authelia/oidc.pub"
passes "stack-setup: writes the hash of the password for each user" \
	test "$(grep --count "password: 'hash of dragoneye'" "$DRAGONEYE_STATE/authelia/users.yml")" = 3

# Authelia cannot read its database with another key, and the relay forgets no device.
state_of >"$work/before"
passes "stack-setup: starts a second time" setup
passes "stack-setup: keeps each secret on a restart" diff "$work/before" <(state_of)
: >"$DRAGONEYE_STATE/authelia/jwt"
passes "stack-setup: starts after an interrupted start" setup
passes "stack-setup: replaces an empty secret" test -s "$DRAGONEYE_STATE/authelia/jwt"

passes "stack-setup: builds the relay of the checkout" setup build_relay
passes "stack-setup: builds it with Gradle" grep --quiet ':relay:installDist' "$BUILDS"
rm "$BUILDS"
DRAGONEYE_RELAY=/nix/store/relay passes "stack-setup: accepts another relay" setup build_relay
passes "stack-setup: does not build another relay" test ! -e "$BUILDS"
