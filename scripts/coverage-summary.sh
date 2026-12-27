#!/usr/bin/env bash
# Prints the line coverage of each module as a Markdown table: coverage-summary.sh <new file> <old file>
# It writes the numbers to the new file. If the old file exists, the table has the change since then.
set -euo pipefail
new=$1 old=$2

reports=()
while IFS= read -r report; do
	reports+=("$report")
done < <(find . -path ./testing -prune -o -path '*/build/reports/kover/report.xml' -print | sort)
[ "${#reports[@]}" -gt 0 ] || {
	echo "coverage-summary: there is no report of Kover. Run gradle koverXmlReport first" >&2
	exit 1
}

for report in "${reports[@]}"; do
	module=${report#./}
	module=${module%/build/reports/kover/report.xml}
	counter='/report/counter[@type="LINE"]'
	printf '%s\t%s\t%s\n' "$module" "$(xmllint --xpath "string($counter/@covered)" "$report")" \
		"$(xmllint --xpath "string($counter/@missed)" "$report")"
done >"$new"

previous=/dev/null
[ ! -f "$old" ] || previous=$old

echo "## Line coverage"
echo
echo "| Module | Coverage | Change |"
echo "| --- | --- | --- |"
awk -F '\t' '
	function percent(covered, missed) { return 100 * covered / (covered + missed) }
	function row(name, now, before) {
		printf "| %s | %.1f %% | %s |\n", name, now, before == "" ? "" : sprintf("%+.1f", now - before)
	}
	# A module that only has tests has no line to cover.
	$2 + $3 == 0 { next }
	FILENAME != new { before[$1] = percent($2, $3); old_covered += $2; old_missed += $3; next }
	{ covered += $2; missed += $3; row("`" $1 "`", percent($2, $3), before[$1]) }
	END { row("**All**", percent(covered, missed), old_covered ? percent(old_covered, old_missed) : "") }
' new="$new" "$previous" "$new"
