# shellcheck shell=bash
# Shared by the commands of nix/stack.nix and by e2e.sh.

# redact copies its input without the tokens and secrets of the test stack.
redact() {
	sed -E -e 's/authelia_(at|rt|ac)_[A-Za-z0-9_.~-]+/<redacted>/g' -e 's/eyJ[A-Za-z0-9_.-]+/<redacted>/g' \
		-e 's/glsa_[A-Za-z0-9_]+/<redacted>/g' -e 's/[0-9a-f]{64}/<redacted>/g' \
		-e 's/((request_uri|consent_id|flow_id|state|nonce|code_challenge)(=|%3D))[^&" ]+/\1<redacted>/g'
}
