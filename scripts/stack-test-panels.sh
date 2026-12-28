# shellcheck shell=bash
# The checks of the `stack-test` command for the dashboards of the panel types. nix/stack.nix embeds this file
# after stack-test-lib.sh. The tests of the app depend on these dashboards and on their data.

# panel_query <title of the panel> <dashboard> prints the body of a query with the targets of the panel.
panel_query() {
	local token
	token=$(token viewer access_token)
	api "$token" "$GRAFANA_URL/api/dashboards/uid/dragoneye-$2" | jq --compact-output --arg title "$1" '
		{from: "now-5m", to: "now", queries: [.dashboard.panels[] | select(.title == $title) | .targets[]
			| . + {intervalMs: 5000, maxDataPoints: 100}]}'
}

# panel_answers <name> <dashboard> <title of the panel> <jq filter>
panel_answers() {
	local query user
	query=$(panel_query "$3" "$2") || return
	for user in dragon editor viewer; do
		check "panels: $1, for $user" retry json "$4" api "$(token "$user" access_token)" \
			--json "$query" "$GRAFANA_URL/api/ds/query"
	done
}

panel_checks() {
	local family feed=https://feed.$DRAGONEYE_DOMAIN:8443/feed.xml
	for family in data distributions categories xy lists diagrams profiles; do
		endpoint GET "$GRAFANA_URL" "/api/dashboards/uid/dragoneye-$family" 200 '.dashboard.panels | length > 1'
	done

	panel_answers "TestData gives a table with fixed values" data "Sorted and named" \
		'.results.A.frames | length == 1 and .[0].data.values[2] == [10, 4, 7, 12, 3]'
	panel_answers "TestData gives a wave with the times of the window" distributions "Values of a sensor" \
		'.results.A.frames[0].data.values | (.[0] | length > 50) and (.[1] | max == 64 and min == 39)'
	panel_answers "Prometheus gives a native histogram as cells" distributions "Native histogram" \
		'any(.results.A.frames[]; .schema.meta.type == "heatmap-cells" and ([.data.values[3][] | select(. > 0)] | length > 0))'
	panel_answers "Prometheus gives the buckets of the same metric" distributions "Classic buckets" \
		'.results.A.frames | length > 2 and all(.[]; .schema.fields[1].labels.le | length > 0)'
	panel_answers "TestData gives the categories of a chart" categories "Units and price" \
		'.results.A.frames | length == 1 and .[0].data.values == [["apple","pear","plum"],[14,19,3],[2,1,0]]'
	panel_answers "TestData gives the rising speed of an engine" xy "Engine" \
		'.results.A.frames[0].data.values[0] | length == 21 and . == (sort | unique)'
	panel_answers "TestData gives three numbers for each point" xy "Load against temperature" \
		'.results.A.frames[0].data.values | length == 3 and all(.[]; length == 50)'
	panel_answers "TestData gives the prices and the volume of each minute" xy "Price" \
		'.results.A.frames[0].data.values | length == 6 and .[1][1:] == .[4][:-1]'

	check "panels: Prometheus has the rules of the alert list" retry json \
		'[.data.groups[].rules[] | select(.type == "alerting" and .state != "inactive").name] | index("AlwaysFiring") and index("AlwaysPending")' \
		api "$(token viewer access_token)" "$GRAFANA_URL/api/datasources/proxy/uid/prometheus/api/v1/rules"
	endpoint GET "$GRAFANA_URL" "/api/search?type=dash-db&query=Panel" 200 'any(.[]; .uid == "dragoneye-lists")'

	panel_answers "TestData gives the nodes and the edges of a graph" diagrams "Services" \
		'[.results.nodes, .results.edges | .frames[0].data.values[0] | length] == [4, 4]'

	panel_answers "TestData gives the level of a canvas" diagrams "Tank" \
		'.results.A.frames[0].data.values | flatten | index([72]) != null'

	panel_answers "TestData gives the places of a map" diagrams "Cities" \
		'.results.A.frames[0].data.values[1] | length == 3'

	panel_answers "TestData gives the calls of a profile" profiles "Profile" \
		'.results.A.frames[0].data.values | [.[0], .[3]] | map(length) == [5, 5]'

	panel_answers "TestData gives the spans of a trace" profiles "Trace" \
		'.results.A.frames[0].data.values[1] == ["a", "b", "c"]'

	check "panels: the feed has its entries" health "$feed"
	check "panels: the feed is RSS" test "$(http "$feed" | grep --count '<item>')" = 2
}
