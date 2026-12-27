# shellcheck shell=bash
# The push checks of the `stack-test` command. nix/stack.nix embeds this file after stack-test-lib.sh.
NTFY_URL=https://ntfy.$DRAGONEYE_DOMAIN:8443
RELAY_DEVICES=$RELAY_URL/api/v1/devices

# subscription <endpoint URL> prints a registration with the keys of the example in RFC 8291.
subscription() {
	jq --null-input --compact-output --arg url "$1" '{
		type: "unifiedpush",
		url: $url,
		publicKey: "BCVxsr7N_eNgVRqvHtD0zTZsEc6-VV-JvLexhqUzORcxaOzi6-AYWXvTBHm4bjyPjs7Vd8pZGH6SRpkNtoIAiw4",
		auth: "BTBZMqHH6r4Tts7J_aSIgg"
	}'
}

# messages <topic> prints a list with the messages that ntfy has.
messages() { http "$NTFY_URL/$1/json?poll=1" | jq --slurp '.'; }

# device <method> <token> <ID> <curl arguments...>
device() { api "$2" --request "$1" "$RELAY_DEVICES/$3" "${@:4}"; }

# no_message_for <token> <topic> <count> <alert> waits until the relay has the alert, and then for a wrong message.
no_message_for() {
	retry json '.occurrences | length == 1' read_history "$1" "$4" || return
	sleep 2
	json "length == $3" messages "$2"
}

is_refusal='.message | length > 0'

# push_checks <access token of the relay> <secret of the webhook>
push_checks() {
	local relay_token=$1 webhook_secret=$2 id topic alert endpoint
	id=$(</proc/sys/kernel/random/uuid)
	topic=up$(openssl rand -hex 8)
	alert=stack-push-$(openssl rand -hex 8)
	endpoint=$(subscription "$NTFY_URL/$topic?up=1")

	check "push: Caddy gives a valid certificate for the host of ntfy" health "$NTFY_URL/v1/health"
	check "push: other users of the machine cannot read the endpoints in the database" \
		test "$(stat --format %A "$DRAGONEYE_STATE/relay/history.db" | cut --characters 8-10)" = ---
	check "push: the relay offers its key for UnifiedPush, and no FCM" \
		answers 200 '(.vapidKey | length == 87) and .fcm == null' "$relay_token" "$RELAY_URL/api/v1/push"
	check "push: the relay refuses a device without a token" \
		refused_with_401 http --request PUT "$RELAY_DEVICES/$id" --json "$endpoint"
	check "push: the relay refuses a device with the secret of the webhook" \
		refused_with_401 device PUT "$webhook_secret" "$id" --json "$endpoint"
	check "push: the relay refuses an endpoint without TLS" \
		answers 400 "$is_refusal" "$relay_token" --request PUT "$RELAY_DEVICES/$id" --json "${endpoint/https:/http:}"

	check "push: the relay registers a device" accepted device PUT "$relay_token" "$id" --json "$endpoint"
	check "push: Alertmanager accepts the alert of the test" send_alert "$alert" 600
	check "push: ntfy has an encrypted message for the alert" \
		retry json 'length == 1 and .[0].encoding == "base64"' messages "$topic"
	check "push: Alertmanager accepts the end of the alert" send_alert "$alert" 0
	check "push: ntfy has a second message for the end" retry json 'length == 2' messages "$topic"

	check "push: the relay refuses to remove a device without a token" \
		refused_with_401 http --request DELETE "$RELAY_DEVICES/$id"
	check "push: the relay removes the device" accepted device DELETE "$relay_token" "$id"
	check "push: Alertmanager accepts an alert after that" send_alert "$alert-late" 600
	check "push: the removed device gets no message" no_message_for "$relay_token" "$topic" 2 "$alert-late"
	check "push: Alertmanager accepts the end of the last alert" send_alert "$alert-late" 0
}

accepted() { "$@" && expect_status 204; }
