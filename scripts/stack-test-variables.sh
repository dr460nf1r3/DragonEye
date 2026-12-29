# shellcheck shell=bash
# The checks of the dashboard variables for the `stack-test` command. nix/stack.nix embeds this file after
# stack-test-lib.sh. They prove the facts of docs/specs/variables.md that the app depends on.

VARIABLE_API=/apis/dashboard.grafana.app

# schema_check <UID> <saved form> compares both forms in which the app can read the dashboard.
schema_check() {
	endpoint GET "$GRAFANA_URL" "$VARIABLE_API/v1/namespaces/default/dashboards/$1" 200 \
		".status.conversion.storedVersion == \"$2\" and (.spec.templating.list | length > 0)"
	endpoint GET "$GRAFANA_URL" "$VARIABLE_API/v2/namespaces/default/dashboards/$1" 200 '.spec.variables | length > 0'
}

# grouped <name> <JSON with more fields of the query> <jq filter for the labels of the frames>
grouped() {
	local user body
	body=$(jq --null-input --compact-output --argjson more "$2" '{from: "now-5m", to: "now", queries: [
		{refId: "A", datasource: {uid: "prometheus"}, expr: "sum(up)", instant: true, range: false} + $more]}')
	for user in dragon editor viewer; do
		check "variables: $1, for $user" retry answers 200 "[.results.A.frames[].schema.fields[1].labels] | $3" \
			"$(token "$user" access_token)" --json "$body" "$GRAFANA_URL/api/ds/query"
	done
}

variables_checks() {
	local name sections=dragoneye-sections list="$VARIABLE_API/v2beta1/namespaces/default/variables"
	for name in variables filters repeats; do
		schema_check "dragoneye-$name" v0alpha1
	done
	schema_check "$sections" v2

	# Only the v2 form has the variables of a row or a tab and the conditions.
	endpoint GET "$GRAFANA_URL" "$VARIABLE_API/v2/namespaces/default/dashboards/$sections" 200 \
		'.spec.layout.spec.tabs | ([.[0].spec.layout.spec.rows[1].spec.variables[].spec.name] == ["level", "job"])
			and .[3].spec.conditionalRendering.spec.visibility == "show"'
	endpoint GET "$GRAFANA_URL" "/api/dashboards/uid/$sections" 200 \
		'[.dashboard.templating.list[].name] == ["env", "level", "zone"] and ([.. | objects | keys[]] | index("conditionalRendering") == null)'

	grouped "a query without a group has one series" '{}' '. == [{}]'
	grouped "Prometheus groups by the labels in groupByKeys" '{"groupByKeys": ["job"]}' 'map(.job) | index("node") and index("grafana")'

	endpoint GET "$GRAFANA_URL" "$list?limit=500&labelSelector=!grafana.app/folder" 200 '[.items[].spec.spec.name] == ["shared_global"]'
	endpoint GET "$GRAFANA_URL" "$list?limit=500&labelSelector=grafana.app/folder=dragoneye" 200 \
		'[.items[].spec.spec.name] == ["shared_folder"]'
	endpoint GET "$GRAFANA_URL" "$VARIABLE_API/v1/namespaces/default/dashboards/dragoneye-shared" 200 \
		'.metadata.annotations | ."grafana.app/folder" == "dragoneye"
			and (."grafana.app/useCrossDashboardVariables" | fromjson) == {global: "all", folder: ["shared_folder"]}'
	check "variables: a Viewer cannot create a shared variable" answers 403 '.reason == "Forbidden"' \
		"$(token viewer access_token)" --json '{"apiVersion": "dashboard.grafana.app/v2beta1", "kind": "Variable",
			"metadata": {"name": "x"}, "spec": {"kind": "TextVariable", "spec": {"name": "x"}}}' "$GRAFANA_URL$list"
}
