# shellcheck shell=bash
# Embedded into the `stack-test` command by nix/stack.nix. Checks the login flows and APIs that the app uses.
# The fixture users have the Grafana roles Admin (dragon), Editor (editor) and Viewer (viewer).
GRAFANA_URL=https://grafana.$DRAGONEYE_DOMAIN:8443
APP_URI=org.dr460nf1r3.dragoneye:/oauth2redirect
SECOND_APP_URI=org.dr460nf1r3.dragoneye://oauth2redirect

start_stack
check "stack: all processes are ready" stack_ready
print_start

check "tls: Authelia answers with a valid certificate" health "$AUTH_URL/api/health"
check "tls: Grafana answers with a valid certificate" health "$GRAFANA_URL/api/health"
check "tls: the Prometheus host has a valid certificate" http "$PROMETHEUS_URL"
check "tls: the Alertmanager host has a valid certificate" http "$ALERTMANAGER_URL"
check "anonymous: Prometheus refuses a request without a token" anonymous_refused "$PROMETHEUS_URL/api/v1/query?query=up"
check "anonymous: Alertmanager refuses a request without a token" anonymous_refused "$ALERTMANAGER_URL/api/v2/alerts"

for user in dragon editor viewer; do
	check "login: Authelia accepts the password of $user" login "$user"
	check "login: $user gets tokens with the code flow and PKCE" identity_flow "$user" "$user" "$LOOPBACK_URL"
done
check "login: the custom scheme redirect gives tokens" identity_flow scheme dragon "$APP_URI"
check "login: the custom scheme redirect with two slashes gives tokens" identity_flow scheme2 dragon "$SECOND_APP_URI"
admin=$(token dragon access_token)
editor=$(token editor access_token)
viewer=$(token viewer access_token)
check "login: the answer has an id_token" has_token dragon id_token
check "login: the answer has a refresh_token" has_token dragon refresh_token
check "login: the access token is a JWT with RS256" json '.alg == "RS256"' jwt_part 0 "$admin"
check "login: the access token has the claims for Grafana" \
	json '.preferred_username == "dragon" and .email == "dragon@dragoneye.test" and .groups == ["admins"]' jwt_part 1 "$admin"

check "grafana: the token belongs to the user dragon" json '.login == "dragon"' api "$admin" "$GRAFANA_URL/api/user"
check "grafana: dragon has the role Admin" json '.[0].role == "Admin"' api "$admin" "$GRAFANA_URL/api/user/orgs"
check "grafana: editor has the role Editor" json '.[0].role == "Editor"' api "$editor" "$GRAFANA_URL/api/user/orgs"
check "grafana: viewer has the role Viewer" json '.[0].role == "Viewer"' api "$viewer" "$GRAFANA_URL/api/user/orgs"
query='{"from":"now-5m","to":"now","queries":[{"refId":"A","datasource":{"uid":"prometheus"},"expr":"up","instant":true}]}'
check "grafana: the query up returns frames" \
	retry json '.results.A.frames | length > 0' api "$admin" --json "$query" "$GRAFANA_URL/api/ds/query"
# Grafana gives the results of the other queries in the body when one query fails.
broken=$(jq --compact-output '.queries += [.queries[0] + {refId: "B", expr: "sum("}]' <<<"$query")
endpoint POST "$GRAFANA_URL" /api/ds/query 400 \
	'(.results.A.frames | length > 0) and (.results.B.error | test("parse error"))' --json "$broken"
endpoint GET "$GRAFANA_URL" /api/health 200 '.version | length > 0'
endpoint GET "$GRAFANA_URL" /api/frontend/settings 200 \
	'(.buildInfo.version | length > 0) and .datasources.Prometheus.uid == "prometheus" and .datasources.Prometheus.jsonData.timeInterval == "5s"'
endpoint GET "$GRAFANA_URL" /api/datasources 200 \
	'map({(.uid): .type}) | add == {prometheus: "prometheus", "prometheus-b": "prometheus", alertmanager: "alertmanager", loki: "loki", testdata: "grafana-testdata-datasource"}'
endpoint GET "$GRAFANA_URL" /api/datasources/uid/prometheus 200 '.type == "prometheus"'
endpoint GET "$GRAFANA_URL" '/api/search?type=dash-db' 200 'any(.[]; .uid == "dragoneye-node")'
endpoint GET "$GRAFANA_URL" /api/dashboards/uid/dragoneye-node 200 '.dashboard.panels | length > 0'
endpoint GET "$GRAFANA_URL" /api/dashboards/uid/dragoneye-panels 200 \
	'.dashboard.panels | any(.[]; .repeat == "job") and any(.[]; .collapsed and (.panels | length == 1))'
# The app reads only the classic JSON model, so Grafana must convert a dashboard that was saved in schema v2.
endpoint GET "$GRAFANA_URL" /api/dashboards/uid/dragoneye-v2 200 \
	'.dashboard | .panels[0].targets[0].refId == "A" and .templating.list[0].name == "job"'
star=/api/user/stars/dashboard/uid/dragoneye-node
endpoint POST "$GRAFANA_URL" "$star" 200 true
endpoint GET "$GRAFANA_URL" /api/user/stars 200 'index("dragoneye-node") != null'
endpoint DELETE "$GRAFANA_URL" "$star" 200 true
endpoint GET "$GRAFANA_URL" /api/annotations 200 'type == "array"'

# A profile without OIDC signs in with a password that Grafana knows, or with the token of a service account.
check "password: Grafana accepts the local user" local_answers 200 '.login == "local"' dragon:eye "$GRAFANA_URL/api/user"
check "password: the local user has the role Editor" \
	local_answers 200 '.[0].role == "Editor"' dragon:eye "$GRAFANA_URL/api/user/orgs"
check "password: the local user reads a dashboard" \
	local_answers 200 '.dashboard.uid == "dragoneye-node"' dragon:eye "$GRAFANA_URL/api/dashboards/uid/dragoneye-node"
check "password: Grafana refuses a wrong password" \
	local_answers 401 '.message | length > 0' dragon "$GRAFANA_URL/api/user"
service_token=$(<"$DRAGONEYE_STATE/grafana-viewer-token")
check "service account: only the owner can read the file of the token" \
	test "$(stat --format %a "$DRAGONEYE_STATE/grafana-viewer-token")" = 600
check "service account: Grafana gives its name" \
	answers 200 '.login | test("dragoneye-viewer")' "$service_token" "$GRAFANA_URL/api/user"
check "service account: the token reads a dashboard" \
	answers 200 '.dashboard.uid == "dragoneye-node"' "$service_token" "$GRAFANA_URL/api/dashboards/uid/dragoneye-node"
check "service account: a Viewer cannot write a dashboard" answers 403 '.message | length > 0' "$service_token" \
	--json '{"dashboard": {"title": "Not permitted"}}' "$GRAFANA_URL/api/dashboards/db"
check "service account: Grafana refuses another token" \
	answers 401 '.message | length > 0' "${service_token}0" "$GRAFANA_URL/api/user"

check "bearer: dragon gets a token for the hosts as resource" api_flow api dragon resource
opaque=$(token api access_token)
check "bearer: Prometheus answers the query up" retry has_samples "$opaque" "$PROMETHEUS_URL"
check "bearer: Alertmanager has the alert AlwaysFiring" retry has_alert "$opaque" "$ALERTMANAGER_URL"
check "bearer: Alertmanager creates and expires a silence" silence_cycle "$opaque" "$ALERTMANAGER_URL"
# Authelia compares an audience with the complete request URL. Only a resource also covers the paths below it.
check "bearer: dragon gets a token for the hosts as audience" api_flow audience dragon audience
check "bearer: Prometheus refuses the token with the audience" \
	token_refused "$(token audience access_token)" "$PROMETHEUS_URL/api/v1/query?query=up"

check "isolation: Prometheus refuses the JWT" token_refused "$admin" "$PROMETHEUS_URL/api/v1/query?query=up"
check "isolation: Alertmanager refuses the JWT" token_refused "$admin" "$ALERTMANAGER_URL/api/v2/alerts"
check "isolation: Grafana refuses the opaque token" token_refused "$opaque" "$GRAFANA_URL/api/user"
# Grafana gives the message ID jwt.invalid if the audience is wrong, and a different one if only the user name is missing.
check "isolation: Grafana refuses the id_token because of its audience" \
	answers 401 '.messageId == "jwt.invalid"' "$(token dragon id_token)" "$GRAFANA_URL/api/user"

# The app reaches Prometheus and Alertmanager only through the data source proxy of Grafana.
proxy=$GRAFANA_URL/api/datasources/proxy/uid
now=$(date +%s)
range="query=up&start=$((now - 60))&end=$now&step=15"
success='.status == "success" and (.data | length > 0)'
endpoint GET "$proxy/prometheus" '/api/v1/query?query=up' 200 "$success"
endpoint POST "$proxy/prometheus" /api/v1/query 200 "$success" --data query=up
endpoint GET "$proxy/prometheus" "/api/v1/query_range?$range" 200 "$success"
endpoint POST "$proxy/prometheus" /api/v1/query_range 200 "$success" --data "$range"
for path in labels label/__name__/values 'series?match[]=up' metadata targets rules alerts \
	status/buildinfo status/runtimeinfo status/tsdb status/config status/flags; do
	endpoint GET "$proxy/prometheus" "/api/v1/$path" 200 "$success"
done
endpoint POST "$proxy/prometheus" /-/reload 403 '.message | test("not allowed")'

endpoint GET "$proxy/alertmanager" /api/v2/alerts 200 'any(.[]; .labels.alertname == "AlwaysFiring")'
endpoint GET "$proxy/alertmanager" /api/v2/alerts/groups 200 'any(.[].alerts[]; .labels.alertname == "AlwaysFiring")'
endpoint GET "$proxy/alertmanager" /api/v2/silences 200 'type == "array"'
endpoint GET "$proxy/alertmanager" /api/v2/status 200 '.versionInfo.version | length > 0'
endpoint GET "$proxy/alertmanager" /api/v2/receivers 200 'any(.[]; .name == "default")'
check "proxy: alertmanager: editor creates and expires a silence" silence_cycle "$editor" "$proxy/alertmanager"
check "proxy: alertmanager: dragon creates and expires a silence, viewer only reads it" \
	silence_cycle "$admin" "$proxy/alertmanager" "$viewer"

logs_checks "$proxy"
variables_checks
panel_checks
annotation_checks "$proxy"

# Alertmanager sends each alert to the relay. The relay knows only its two secrets and no login of Grafana.
relay_webhook=$RELAY_URL/api/v1/webhook/alertmanager
relay_status=$RELAY_URL/api/v1/status
relay_token=$(<"$DRAGONEYE_STATE/relay/access-token")
webhook_secret=$(<"$DRAGONEYE_STATE/alertmanager/webhook-secret")
any_history=$(history_query none)
check "relay: Caddy gives a valid certificate for its host" health "$RELAY_URL/api/v1/health"
check "relay: only the owner can read the secret of the webhook" \
	test "$(stat --format %a "$DRAGONEYE_STATE/alertmanager/webhook-secret")" = 600
check "relay: only the owner can read the access token" \
	test "$(stat --format %a "$DRAGONEYE_STATE/relay/access-token")" = 600
check "relay: the webhook refuses a request without the secret" refused_with_401 http "$relay_webhook" --json '{"alerts":[]}'
check "relay: the webhook refuses the access token" refused_with_401 api "$relay_token" "$relay_webhook" --json '{"alerts":[]}'
check "relay: the history refuses a request without a token" refused_with_401 http "$RELAY_HISTORY" --json "$any_history"
check "relay: the history refuses a wrong token" \
	refused_with_401 api "${relay_token}0" "$RELAY_HISTORY" --json "$any_history"
check "relay: the history refuses the secret of the webhook" \
	refused_with_401 api "$webhook_secret" "$RELAY_HISTORY" --json "$any_history"
check "relay: the history refuses a login of Grafana" refused_with_401 api "$admin" "$RELAY_HISTORY" --json "$any_history"
check "relay: the status refuses a request without a token" refused_with_401 http "$relay_status"
check "relay: the status refuses a wrong token" refused_with_401 api "${relay_token}0" "$relay_status"
check "relay: the status refuses the secret of the webhook" refused_with_401 api "$webhook_secret" "$relay_status"
check "relay: the status refuses a login of Grafana" refused_with_401 api "$admin" "$relay_status"
app_version=$(sed -nE 's/^ *versionName = "(.*)"$/\1/p' "${root:?}/app/build.gradle.kts")
check "relay: the status has the version of the build and a start in the past" \
	answers 200 ".version == \"$app_version\" and (.startedAt[:19] + \"Z\" | fromdate) <= now" \
	"$relay_token" "$relay_status"
is_open='.occurrences | length == 1 and .[0].resolvedAt == null'
is_closed='.occurrences | length == 1 and .[0].resolvedAt != null'
alert=stack-test-$(openssl rand -hex 8)
# A running stack can already have the time of an older webhook.
before_alert=$(date --utc +%FT%T)
check "relay: Alertmanager accepts the alert of the test" send_alert "$alert" 600
check "relay: the history has the alert that fires" retry json "$is_open" read_history "$relay_token" "$alert"
check "relay: Alertmanager accepts the end of the alert" send_alert "$alert" 0
check "relay: the history has the same alert with its end" retry json "$is_closed" read_history "$relay_token" "$alert"
check "relay: the status has the time of the webhook" \
	retry answers 200 ".lastWebhookAt[:19] >= \"$before_alert\"" "$relay_token" "$relay_status"
silenced=$alert-silenced
check "relay: Alertmanager silences the second alert" silence_alert "$silenced"
check "relay: Alertmanager accepts the silenced alert" send_alert "$silenced" 600
check "relay: the history has the silenced alert" retry json "$is_open" read_history "$relay_token" "$silenced"
check "relay: Alertmanager accepts the end of the silenced alert" send_alert "$silenced" 0
check "relay: the history has the end of the silenced alert" \
	retry json "$is_closed" read_history "$relay_token" "$silenced"

push_checks "$relay_token" "$webhook_secret"

check "refresh: dragoneye gets a new access token" refresh dragon2 dragon dragoneye
check "refresh: Grafana accepts the new token" \
	json '.login == "dragon"' api "$(token dragon2 access_token)" "$GRAFANA_URL/api/user"
check "refresh: dragoneye-api gets a new access token" refresh api2 api dragoneye-api
check "refresh: Prometheus accepts the new token" has_samples "$(token api2 access_token)" "$PROMETHEUS_URL"

outage_checks "$(token dragon2 access_token)"

summary
