#!/usr/bin/env bash
# Makes a keystore for a test and prints the fingerprint of its certificate: make-test-key.sh <keystore> <password>
# The real key is never made with this script. docs/src/releases.md has the steps for it.
set -euo pipefail

export DRAGONEYE_TEST_PASSWORD=$2
keytool -genkeypair -keystore "$1" -storetype PKCS12 -storepass:env DRAGONEYE_TEST_PASSWORD -alias dragoneye \
	-keyalg RSA -keysize 2048 -validity 2 -dname "CN=Test" >&2
keytool -exportcert -keystore "$1" -storepass:env DRAGONEYE_TEST_PASSWORD -alias dragoneye 2>/dev/null |
	sha256sum | cut -d ' ' -f 1
