# shellcheck shell=bash
# Starts the relay of the test stack, which sends push messages to ntfy through Caddy.
state=$DRAGONEYE_STATE/relay

# The store only has a public certificate, but keytool wants a password.
rm -f "$state/trust.p12"
keytool -importcert -noprompt -alias caddy -file "$DRAGONEYE_STATE/caddy/pki/authorities/local/root.crt" \
	-keystore "$state/trust.p12" -storetype PKCS12 -storepass dragoneye 2>/dev/null
echo "127.0.0.1 ntfy.$DRAGONEYE_DOMAIN" >"$state/hosts"

# A machine can have a proxy in this variable, and the relay must not ask it for a local address.
unset JAVA_TOOL_OPTIONS
export JAVA_OPTS="-Djavax.net.ssl.trustStore=$state/trust.p12 -Djavax.net.ssl.trustStorePassword=dragoneye"
# The names of the stack need a DNS server only here, because each other client connects to Caddy directly.
JAVA_OPTS+=" -Djdk.net.hosts.file=$state/hosts"
exec "$DRAGONEYE_RELAY/bin/dragoneye-relay"
