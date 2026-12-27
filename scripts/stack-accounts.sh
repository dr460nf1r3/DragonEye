# shellcheck shell=bash
# Embedded into the `stack-accounts` command by nix/stack.nix, which process-compose runs when Grafana is ready.
# Creates what Grafana keeps in its database: a local user, the token of a service account and two shared variables.
# It keeps them on a restart.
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

# shared_variable <name> <value> [folder UID] creates a variable that a dashboard can take over. The name of the object
# is the name of the variable with the folder, and Grafana refuses another one.
api=/apis/dashboard.grafana.app
shared_variable() {
	local variables=$api/v2beta1/namespaces/default/variables object=$1${3:+--$3}
	if ! grafana GET "$variables/$object" >/dev/null 2>&1; then
		jq --null-input --arg object "$object" --arg name "$1" --arg value "$2" --arg folder "${3:-}" '{
			apiVersion: "dashboard.grafana.app/v2beta1", kind: "Variable",
			metadata: {name: $object, annotations: (if $folder == "" then {} else {"grafana.app/folder": $folder} end)},
			spec: {kind: "CustomVariable", spec: {
				name: $name, query: "\($value),other", current: {text: $value, value: $value}, options: [], multi: false,
				includeAll: false, hide: "dontHide", skipUrlSync: false, allowCustomValue: true
			}}
		}' | grafana POST "$variables" @- >/dev/null
	fi
}
shared_variable shared_global organization
shared_variable shared_folder folder dragoneye
# A dashboard names the shared variables that it uses in an annotation, which the provisioning from a file drops.
dashboards=$api/v2/namespaces/default/dashboards
if ! grafana GET "$dashboards/dragoneye-shared" >/dev/null 2>&1; then
	grafana POST "$dashboards" "@$DRAGONEYE_STACK_SRC/grafana/shared-variables.json" >/dev/null
fi
echo "The local user, the service account and the shared variables are ready"
