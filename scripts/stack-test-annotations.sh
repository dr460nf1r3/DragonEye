# shellcheck shell=bash
# The checks of `stack-test` for the annotations and the alert states of the charts. nix/stack.nix embeds this file
# after stack-test-lib.sh. The annotations come from scripts/stack-accounts.sh.
ANNOTATED=dragoneye-annotations

# may_annotate <user> <true|false> compares what Grafana permits on the dashboard. The app offers only this.
may_annotate() {
	json ".meta.annotationsPermissions.dashboard | [.canAdd, .canEdit, .canDelete] == [$2, $2, $2]" \
		api "$(token "$1" access_token)" "$GRAFANA_URL/api/dashboards/uid/$ANNOTATED"
}

# annotation_checks <base URL of the data source proxy>
annotation_checks() {
	local proxy=$1 annotations="$GRAFANA_URL/api/annotations" user week
	week="from=$((($(date +%s) - 7 * 86400) * 1000))&to=$(date +%s)000"
	for user in dragon editor; do
		check "annotations: Grafana permits all changes to $user" may_annotate "$user" true
	done
	check "annotations: Grafana permits no change to viewer" may_annotate viewer false
	for user in dragon editor viewer; do
		# The number also proves that a second start does not create them again.
		check "annotations: $user reads each annotation of the dashboard one time" answers 200 \
			'[.[] | select(.tags == ["restart"] or .tags == ["maintenance", "node"] or .panelId == 1)] | length == 3' \
			"$(token "$user" access_token)" "$annotations?dashboardUID=$ANNOTATED&$week"
		check "annotations: $user reads the annotation of the organisation by its tag" answers 200 \
			'length == 1 and .[0].dashboardUID == ""' "$(token "$user" access_token)" "$annotations?tags=release&$week"
	done
	check "annotations: Grafana refuses a new annotation of viewer" answers 403 '.message | length > 0' \
		"$(token viewer access_token)" --json "{\"dashboardUID\": \"$ANNOTATED\", \"text\": \"Not permitted\"}" "$annotations"

	endpoint GET "$GRAFANA_URL" /api/annotations/tags 200 '.result.tags | any(.tag == "release")'
	check "alert states: ALERTS has the target that is down" retry answers 200 \
		'.data.result | length == 1 and .[0].metric.instance == "127.0.0.1:9199"' "$(token viewer access_token)" --get \
		--data-urlencode 'query=ALERTS{alertname="TargetDown",alertstate="firing"}' "$proxy/prometheus/api/v1/query"
	check "alert states: ALERTS_FOR_STATE has the time at which it became active" retry answers 200 \
		'.data.result | length == 1 and (.[0].value[1] | tonumber) < now' "$(token viewer access_token)" --get \
		--data-urlencode 'query=ALERTS_FOR_STATE{alertname="TargetDown"}' "$proxy/prometheus/api/v1/query"
	check "alert states: Prometheus evaluates the rule Blinking" retry answers 200 \
		'[.data.groups[].rules[] | select(.name == "Blinking" and .health == "ok")] | length == 1' \
		"$(token viewer access_token)" "$proxy/prometheus/api/v1/rules"
}
