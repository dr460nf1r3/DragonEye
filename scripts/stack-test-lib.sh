# shellcheck shell=bash
# Helpers of the `stack-test` command. nix/stack.nix embeds this file after stack-run-lib.sh.
# Host names need no DNS here, because curl connects every host to the local Caddy.
# stack-run-lib.sh creates this directory and deletes it at the end.
: "${work:?}"
AUTH_URL=https://auth.$DRAGONEYE_DOMAIN:8443
PROMETHEUS_URL=https://prometheus.$DRAGONEYE_DOMAIN:8443
ALERTMANAGER_URL=https://alertmanager.$DRAGONEYE_DOMAIN:8443
RELAY_URL=https://relay.$DRAGONEYE_DOMAIN:8443
RELAY_HISTORY=$RELAY_URL/api/v1/history/query
LOOPBACK_URL=http://127.0.0.1:8765/callback
PASSWORD=dragoneye

checks=0
failures=0

# check <name> <command...>
check() {
	local name=$1
	shift
	checks=$((checks + 1))
	: >"$work/evidence"
	if "$@" >/dev/null 2>"$work/stderr"; then
		echo "ok    $name"
		return
	fi
	failures=$((failures + 1))
	echo "FAIL  $name"
	[[ ! -s $work/stderr ]] || note "stderr: $(<"$work/stderr")"
	print_evidence
}

summary() {
	if ((failures > 0)); then
		echo "$failures of $checks checks failed"
		return 1
	fi
	echo "All $checks checks passed"
}

# http <curl arguments...> prints the body and keeps the status code and the Location header.
http() {
	local argument url='' error
	for argument in "$@"; do
		[[ $argument != https://* ]] || url=$argument
	done
	: >"$work/headers"
	: >"$work/body"
	if ! error=$(curl --silent --show-error --max-time 20 --noproxy '*' --connect-to ::127.0.0.1:8443 \
		--cacert "$DRAGONEYE_STATE/caddy/pki/authorities/local/root.crt" \
		--dump-header "$work/headers" --output "$work/body" "$@" 2>&1); then
		note "$url -> $error"
		return 1
	fi
	note "$url -> HTTP $(status) $(location) $(head --bytes=2000 "$work/body")"
	cat "$work/body"
}
status() { sed -nE '1s/^HTTP[^ ]* ([0-9]+).*/\1/p' "$work/headers"; }
location() { sed -nE 's/^[Ll]ocation: ([^\r]*).*/\1/p' "$work/headers"; }

expect_status() {
	[[ $(status) == "$1" ]] || {
		note "expected HTTP $1"
		return 1
	}
}

# api <token> <curl arguments...>
api() {
	local token=$1
	shift
	[[ -n $token ]] || {
		note "no token, because an earlier login or refresh failed"
		return 2
	}
	http --header "Authorization: Bearer $token" "$@"
}

# as_local <password> <curl arguments...> calls Grafana as the local user of scripts/stack-accounts.sh.
as_local() { http --user "local:$1" "${@:2}"; }

# local_answers <status> <jq filter> <password> <curl arguments...>
local_answers() {
	local expected=$1 filter=$2
	shift 2
	json "$filter" as_local "$@" && expect_status "$expected"
}

# json <jq filter> <command...> is true if the output of the command matches the filter.
json() {
	local filter=$1 output
	shift
	output=$("$@") || return
	jq --exit-status "$filter" <<<"$output" || {
		note "expected: $filter"
		return 1
	}
}

# answers <status> <jq filter> <api arguments...>
answers() {
	local expected=$1 filter=$2
	shift 2
	json "$filter" api "$@" && expect_status "$expected"
}

# endpoint <method> <base URL> <path> <status> <jq filter> <curl arguments...> does one check for each Grafana role.
endpoint() {
	local method=$1 base=$2 path=$3 expected=$4 filter=$5 area=grafana user
	shift 5
	[[ $base != */proxy/uid/* ]] || area="proxy: ${base##*/}"
	for user in dragon editor viewer; do
		check "$area: $method $path gives $expected to $user" answers "$expected" "$filter" \
			"$(token "$user" access_token)" --globoff --request "$method" "$@" "$base$path"
	done
}

refused_by_authelia() {
	[[ $(status) == 401 || ($(status) == 302 && $(location) == "$AUTH_URL/"*) ]] || {
		note "expected HTTP 401 or a redirect to Authelia"
		return 1
	}
}
anonymous_refused() { http "$1" && refused_by_authelia; }
token_refused() { api "$1" "$2" && refused_by_authelia; }

health() { http "$1" && expect_status 200; }

# query_param <name> <url> prints one decoded query parameter.
query_param() {
	jq --null-input --raw-output --arg name "$1" --arg url "$2" '
		$url | split("?")[1] // "" | split("&")[] | split("=")
		| select(.[0] == $name) | .[1:] | join("=") | @urid'
}

# jwt_part <index> <token>
jwt_part() {
	local part
	part=$(jq --null-input --compact-output --arg token "$2" --argjson index "$1" '
		$token | split(".")[$index] | gsub("-"; "+") | gsub("_"; "/") | @base64d | fromjson') || {
		note "the token is missing or is not a JWT"
		return 1
	}
	note "token part $1: $part"
	printf '%s\n' "$part"
}

login() {
	jq --null-input --arg user "$1" --arg password "$PASSWORD" \
		'{username: $user, password: $password, keepMeLoggedIn: false}' |
		http --cookie-jar "$work/$1.cookies" --json @- "$AUTH_URL/api/firstfactor" && expect_status 200
}

new_pkce() {
	verifier=$(openssl rand -hex 32)
	challenge=$(printf %s "$verifier" | openssl dgst -sha256 -binary | openssl base64 -A | tr '+/' '-_' | tr -d '=')
	state=$(openssl rand -hex 16)
}

# authorize <user> <client> <form arguments...> accepts the consent and gives the answer that has the code.
authorize() {
	local user=$1 client=$2 flow next
	shift 2
	[[ -s $work/$user.cookies ]] || {
		note "$user is not logged in"
		return 1
	}
	http --cookie "$work/$user.cookies" --get --data "client_id=$client" "$@" \
		"$AUTH_URL/api/oidc/authorization" >/dev/null || return
	flow=$(query_param flow_id "$(location)")
	[[ -n $flow ]] || {
		note "expected a redirect to the consent page"
		return 1
	}
	next=$(jq --null-input --arg flow "$flow" --arg client "$client" \
		'{flow_id: $flow, client_id: $client, consent: true, pre_configure: false}' |
		http --cookie "$work/$user.cookies" --json @- "$AUTH_URL/api/oidc/consent" |
		jq --raw-output '.data.redirect_uri // empty')
	[[ -n $next ]] || {
		note "Authelia did not accept the consent"
		return 1
	}
	http --cookie "$work/$user.cookies" "$next"
}

# token_request <file> <client> <form arguments...> keeps the answer only if it has an access token.
token_request() {
	local file=$1 client=$2 answer
	shift 2
	answer=$(http --data "client_id=$client" "$@" "$AUTH_URL/api/oidc/token") || return
	expect_status 200 || return
	jq --exit-status '.access_token | length > 0' <<<"$answer" || return
	printf '%s\n' "$answer" >"$work/$file.json"
}
token() { [[ ! -f $work/$1.json ]] || jq --raw-output ".$2 // empty" "$work/$1.json"; }
has_token() {
	[[ -n $(token "$1" "$2") ]] || {
		note "the token answer has no $2"
		return 1
	}
}

# exchange <file> <client> <redirect uri> <code>
exchange() {
	token_request "$1" "$2" --data grant_type=authorization_code --data-urlencode "redirect_uri=$3" \
		--data-urlencode "code=$4" --data "code_verifier=$verifier"
}

# refresh <new file> <old file> <client> must give a new access token.
refresh() {
	has_token "$2" refresh_token || return
	token_request "$1" "$3" --data grant_type=refresh_token \
		--data-urlencode "refresh_token=$(token "$2" refresh_token)" || return
	[[ $(token "$1" access_token) != "$(token "$2" access_token)" ]] || {
		note "the access token did not change"
		return 1
	}
}

# identity_flow <file> <user> <redirect uri> gets the tokens of the client `dragoneye`.
identity_flow() {
	local file=$1 user=$2 redirect_uri=$3 callback
	new_pkce
	authorize "$user" dragoneye --data response_type=code --data-urlencode "redirect_uri=$redirect_uri" \
		--data-urlencode 'scope=openid offline_access profile email groups' --data "state=$state" \
		--data "nonce=$state" --data "code_challenge=$challenge" --data code_challenge_method=S256 || return
	callback=$(location)
	[[ $callback == "$redirect_uri?"* && $(query_param state "$callback") == "$state" ]] || {
		note "expected a redirect to $redirect_uri with the same state"
		return 1
	}
	exchange "$file" dragoneye "$redirect_uri" "$(query_param code "$callback")"
}

# api_flow <file> <user> <audience|resource> gets the tokens of the client `dragoneye-api`.
api_flow() {
	local file=$1 user=$2 target=$3 request_uri form
	new_pkce
	request_uri=$(http "$AUTH_URL/api/oidc/pushed-authorization-request" --data client_id=dragoneye-api \
		--data response_type=code --data response_mode=form_post --data-urlencode "redirect_uri=$LOOPBACK_URL" \
		--data-urlencode 'scope=offline_access authelia.bearer.authz' --data "state=$state" \
		--data-urlencode "$target=$PROMETHEUS_URL" --data-urlencode "$target=$ALERTMANAGER_URL" \
		--data "code_challenge=$challenge" --data code_challenge_method=S256 | jq --raw-output '.request_uri // empty')
	form=$(authorize "$user" dragoneye-api --data-urlencode "request_uri=$request_uri") || return
	if [[ $form != *"<form method=\"post\" action=\"$LOOPBACK_URL\">"* || $form != *"value=\"$state\""* ||
		! $form =~ name=\"code\"\ value=\"([^\"]+)\" ]]; then
		note "expected a form that posts the code and the state to $LOOPBACK_URL"
		return 1
	fi
	exchange "$file" dragoneye-api "$LOOPBACK_URL" "${BASH_REMATCH[1]}"
}

# post_silence <token> <Alertmanager base URL>
post_silence() {
	jq --null-input '{
		matchers: [{name: "alertname", value: "StackTest", isRegex: false, isEqual: true}],
		startsAt: (now | todate), endsAt: (now + 600 | todate), createdBy: "stack-test", comment: "stack-test"
	}' | api "$1" --json @- "$2/api/v2/silences"
}

# silence_cycle <token> <Alertmanager base URL> <read-only token> creates and expires a silence.
# With a read-only token it also proves that this token reads the silence and cannot change it.
silence_cycle() {
	local token=$1 base=$2 reader=${3:-} answer url
	answer=$(post_silence "$token" "$base") || return
	expect_status 200 || return
	url=$base/api/v2/silence/$(jq --raw-output .silenceID <<<"$answer")
	if [[ -n $reader ]]; then
		post_silence "$reader" "$base" || return
		expect_status 403 || return
		api "$reader" --request DELETE "$url" || return
		expect_status 403 || return
	fi
	json '.status.state == "active"' api "${reader:-$token}" "$url" || return
	api "$token" --request DELETE "$url" || return
	expect_status 200 || return
	json '.status.state == "expired"' api "$token" "$url"
}

has_samples() { json '.status == "success" and (.data.result | length > 0)' api "$1" "$2/api/v1/query?query=up"; }
has_alert() { json 'any(.[]; .labels.alertname == "AlwaysFiring")' api "$1" "$2/api/v2/alerts"; }

refused_with_401() { json '.message | length > 0' "$@" && expect_status 401; }

# send_alert <name> <seconds> gives Alertmanager an alert that ends after this time. With 0 seconds it is resolved.
send_alert() {
	alert_start=${alert_start:-$(date --utc +%FT%TZ)}
	jq --null-input --arg name "$1" --arg start "$alert_start" --argjson seconds "$2" \
		'[{labels: {alertname: $name}, startsAt: $start, endsAt: (now + $seconds | todate)}]' |
		curl --silent --show-error --fail --noproxy '*' --json @- http://127.0.0.1:9093/api/v2/alerts
}

# history_query <alert name>
history_query() {
	jq --null-input --compact-output --arg name "$1" '{
		range: {start: (now - 3600 | todate), end: (now + 1 | todate)},
		matchers: [{name: "alertname", value: $name, operation: "="}]
	}'
}

# silence_alert <name> makes a silence of ten minutes, so the relay gets no notification.
silence_alert() {
	jq --null-input --arg name "$1" \
		'{matchers: [{name: "alertname", value: $name, isRegex: false}], startsAt: (now | todate),
			endsAt: (now + 600 | todate), createdBy: "stack-test", comment: "stack-test"}' |
		curl --silent --show-error --fail --noproxy '*' --json @- http://127.0.0.1:9093/api/v2/silences
}

# read_history <token> <alert name>
read_history() { api "$1" "$RELAY_HISTORY" --json "$(history_query "$2")" && expect_status 200; }
