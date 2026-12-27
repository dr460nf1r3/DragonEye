# shellcheck shell=bash
# Sourced into the `stack` command by nix/stack.nix. It creates the state that must not be in git.
state=$DRAGONEYE_STATE
mkdir -p "$state"/{authelia,caddy,grafana,prometheus,alertmanager}

secret() {
	[ -s "$state/authelia/$1" ] || openssl rand -hex 32 >"$state/authelia/$1"
}
secret jwt
secret session
secret storage
secret hmac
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
} >"$state/authelia/users.yml"

export AUTHELIA_IDENTITY_VALIDATION_RESET_PASSWORD_JWT_SECRET_FILE=$state/authelia/jwt
export AUTHELIA_SESSION_SECRET_FILE=$state/authelia/session
export AUTHELIA_STORAGE_ENCRYPTION_KEY_FILE=$state/authelia/storage
export AUTHELIA_IDENTITY_PROVIDERS_OIDC_HMAC_SECRET_FILE=$state/authelia/hmac

stack_info() {
	cat <<INFO
DragonEye test stack
  Authelia      https://auth.$DRAGONEYE_DOMAIN:8443
  Grafana       https://grafana.$DRAGONEYE_DOMAIN:8443
  Prometheus    https://prometheus.$DRAGONEYE_DOMAIN:8443
  Alertmanager  https://alertmanager.$DRAGONEYE_DOMAIN:8443
  Users         dragon (group admins), editor (group editors), viewer (group viewers). Password: dragoneye
  Local user    local (Grafana role Editor). Password: dragon:eye
  Token         $state/grafana-viewer-token (Grafana service account with the role Viewer)
  CA            $state/caddy/pki/authorities/local/root.crt
  OIDC clients  dragoneye (identity, Grafana), dragoneye-api (Prometheus, Alertmanager)
INFO
}
stack_info
