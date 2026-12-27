# shellcheck shell=bash
# Embedded into the `stack-accounts` command by nix/stack.nix, which process-compose runs when Grafana is ready.
# Creates what Grafana keeps in its database: a local user and the token of a service account. It keeps both on a restart.
umask 077
GRAFANA=http://127.0.0.1:3000
LOCAL_USER=local
# The colon proves that Grafana reads everything after the first colon as the password.
LOCAL_PASSWORD=dragon:eye
SERVICE_ACCOUNT=dragoneye-viewer
token_file=$DRAGONEYE_STATE/grafana-viewer-token

# grafana <method> <path> [json] calls the API as the administrator.
grafana() {
	curl --silent --show-error --fail --noproxy '*' --user admin:dragoneye --request "$1" \
		--header 'Content-Type: application/json' ${3:+--data "$3"} "$GRAFANA$2"
}

local_user() { grafana GET "/api/org/users/lookup?query=$LOCAL_USER" | jq --arg login "$LOCAL_USER" '.[] | select(.login == $login) | .userId'; }

if [[ -z $(local_user) ]]; then
	grafana POST /api/admin/users "$(jq --null-input --arg login "$LOCAL_USER" --arg password "$LOCAL_PASSWORD" \
		'{login: $login, name: "Local Editor", email: "\($login)@dragoneye.test", password: $password}')" >/dev/null
fi
# A new user is a Viewer, so the role Editor proves that the tests see this user.
grafana PATCH "/api/org/users/$(local_user)" '{"role": "Editor"}' >/dev/null

token_works() {
	[[ -s $token_file ]] && curl --silent --fail --noproxy '*' --output /dev/null \
		--header @<(printf 'Authorization: Bearer %s' "$(<"$token_file")") "$GRAFANA/api/user"
}

# Grafana shows a token only once. Without it, only a new service account helps.
if ! token_works; then
	for id in $(grafana GET "/api/serviceaccounts/search?query=$SERVICE_ACCOUNT" | jq '.serviceAccounts[].id'); do
		grafana DELETE "/api/serviceaccounts/$id" >/dev/null
	done
	id=$(grafana POST /api/serviceaccounts "{\"name\": \"$SERVICE_ACCOUNT\", \"role\": \"Viewer\"}" | jq .id)
	grafana POST "/api/serviceaccounts/$id/tokens" '{"name": "stack-test"}' | jq --exit-status --raw-output .key >"$token_file"
fi
echo "The local user and the service account are ready"
