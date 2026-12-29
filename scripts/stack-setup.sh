# shellcheck shell=bash
# Sourced into the `stack` command by nix/stack.nix. It creates the state that must not be in git.
state=$DRAGONEYE_STATE
mkdir -p "$state"/{authelia,caddy,grafana,prometheus,alertmanager,relay,ntfy}

# secret <path> makes a random text that only the owner can read.
secret() {
	[ -s "$state/$1" ] || (umask 077 && openssl rand -hex 32 >"$state/$1")
}
secret authelia/jwt
secret authelia/session
secret authelia/storage
secret authelia/hmac
secret alertmanager/webhook-secret
secret relay/access-token
# Alertmanager looks for the file of the secret in the directory of its configuration.
install -m 600 "$DRAGONEYE_STACK_SRC/alertmanager.yml" "$state/alertmanager/alertmanager.yml"
[ -s "$state/authelia/oidc.key" ] || openssl genrsa -out "$state/authelia/oidc.key" 2048 2>/dev/null
# Grafana accepts a key URL only with https, so the test stack gives it the public key as a file.
openssl rsa -in "$state/authelia/oidc.key" -pubout -out "$state/authelia/oidc.pub" 2>/dev/null

if [ ! -s "$state/authelia/password-hash" ]; then
	authelia crypto hash generate argon2 --password dragoneye | sed 's/^Digest: //' >"$state/authelia/password-hash"
fi

# user <name> <display name> <group>
user() {
	cat <<USER
  $1:
    displayname: $2
    password: '$(<"$state/authelia/password-hash")'
    email: $1@dragoneye.test
    groups: [$3]
USER
}
{
	echo 'users:'
	user dragon 'Dragon Admin' admins
	user editor 'Dragon Editor' editors
	user viewer 'Dragon Viewer' viewers
	# Only for tests of the first login. They delete the user in Grafana before.
	user newcomer 'Dragon Newcomer' viewers
} >"$state/authelia/users.yml"

export AUTHELIA_IDENTITY_VALIDATION_RESET_PASSWORD_JWT_SECRET_FILE=$state/authelia/jwt
export AUTHELIA_SESSION_SECRET_FILE=$state/authelia/session
export AUTHELIA_STORAGE_ENCRYPTION_KEY_FILE=$state/authelia/storage
export AUTHELIA_IDENTITY_PROVIDERS_OIDC_HMAC_SECRET_FILE=$state/authelia/hmac

export DRAGONEYE_RELAY_WEBHOOK_SECRET_FILE=$state/alertmanager/webhook-secret
export DRAGONEYE_RELAY_ACCESS_TOKEN_FILE=$state/relay/access-token
export DRAGONEYE_RELAY_ALERTMANAGER_URL=http://127.0.0.1:9093
export DRAGONEYE_RELAY_DATABASE=$state/relay/history.db
export DRAGONEYE_RELAY_GROUPS_FILE=$state/relay/groups.json
echo '{"db": ["team=\"db\""]}' >"$DRAGONEYE_RELAY_GROUPS_FILE"

# Gradle builds only what changed in the checkout, and the nix package starts from nothing after each change. With another
# directory in DRAGONEYE_RELAY, for example the one of the package, the stack does not build the relay.
# Without the daemon, the memory is free again for the stack.
build_relay() {
	[ "$DRAGONEYE_RELAY" = "${root:?}/${built_relay:?}" ] || return 0
	gradle --project-dir "${root:?}" --no-daemon --quiet --configure-on-demand :relay:installDist
}

stack_info() {
	cat <<INFO
DragonEye test stack
  Authelia      https://auth.$DRAGONEYE_DOMAIN:8443
  Grafana       https://grafana.$DRAGONEYE_DOMAIN:8443
  Prometheus    https://prometheus.$DRAGONEYE_DOMAIN:8443
  Alertmanager  https://alertmanager.$DRAGONEYE_DOMAIN:8443
  Relay         https://relay.$DRAGONEYE_DOMAIN:8443
  ntfy          https://ntfy.$DRAGONEYE_DOMAIN:8443
  Feed          https://feed.$DRAGONEYE_DOMAIN:8443/feed.xml
  Users         dragon (group admins), editor (group editors), viewer and newcomer (group viewers). Password: dragoneye
  Local user    local (Grafana role Editor). Password: dragon:eye
  Token         $state/grafana-viewer-token (Grafana service account with the role Viewer)
  Relay token   $state/relay/access-token
  CA            $state/caddy/pki/authorities/local/root.crt
  OIDC clients  dragoneye (identity, Grafana), dragoneye-api (Prometheus, Alertmanager)
INFO
}
stack_info
