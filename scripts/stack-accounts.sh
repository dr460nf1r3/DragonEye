# shellcheck shell=bash
# Embedded into the `stack-accounts` command by nix/stack.nix, which process-compose runs when Grafana is ready.
# Creates what Grafana keeps in its database: a local user, the token of a service account and the annotations of a
# dashboard. It keeps all of them on a restart.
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
DASHBOARD=dragoneye-annotations
# annotate <minutes ago> <length in minutes> <json> creates an annotation. A length of 0 is a point in time.
annotate() {
	grafana POST /api/annotations "$(jq --null-input --argjson ago "$1" --argjson length "$2" --argjson more "$3" \
		'(now - $ago * 60) * 1000 | floor | {time: ., timeEnd: (. + $length * 60000)} + $more')" >/dev/null
}

# Grafana cannot provision annotations. It is ready before it has read the files of the dashboards.
tries=60
until grafana GET "/api/dashboards/uid/$DASHBOARD" >/dev/null 2>&1; do
	((tries -= 1)) || { echo "Grafana has no dashboard $DASHBOARD after a minute" >&2 && exit 1; }
	sleep 1
done
if [[ $(grafana GET "/api/annotations?dashboardUID=$DASHBOARD" | jq length) == 0 ]]; then
	annotate 5 0 '{"dashboardUID": "'$DASHBOARD'", "text": "Restarted Prometheus", "tags": ["restart"]}'
	annotate 10 3 '{"dashboardUID": "'$DASHBOARD'", "tags": ["maintenance", "node"],
		"text": "<b>Maintenance</b> of the node, see <a href=\"https://docs.example/node\">the plan</a>"}'
	annotate 7 0 '{"dashboardUID": "'$DASHBOARD'", "panelId": 1, "text": "Changed the scrape interval", "tags": []}'
	annotate 12 0 '{"text": "Release 1.2 of the relay", "tags": ["release", "relay"]}'
fi
echo "The local user, the service account and the annotations are ready"
