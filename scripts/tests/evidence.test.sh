#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"
# shellcheck source=scripts/redact-lib.sh
source "$scripts/redact-lib.sh"
# e2e.sh starts an emulator, so the test takes only this function from it.
eval "$(sed -n '/^save_evidence() {/,/^}/p' "$scripts/e2e.sh")"

evidence=$work/evidence
secret=$(printf '0123456789abcdef%.0s' {1..4})
mkdir "$evidence"
adb() { echo screenshot; }
# A stack whose processes each write a secret to their log.
process-compose() {
	case "$*" in
	*"process list"*) printf '%s\n' relay ntfy node-exporter ;;
	*"process logs"*) echo "$4 used authelia_at_abc.def, eyJhbGciOi.eyJzdWIi.c2ln and $secret" ;;
	esac
}

passes "e2e: saves the evidence" save_evidence full
for service in relay ntfy node-exporter; do
	prints "e2e: has the log of $service" "$service used <redacted>, <redacted> and <redacted>" cat "$evidence/$service.log"
done
