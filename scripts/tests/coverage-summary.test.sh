#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

# report <module> <missed> <covered> writes the report of Kover, whose class has other numbers than the module.
report() {
	mkdir -p "$1/build/reports/kover"
	cat >"$1/build/reports/kover/report.xml" <<-XML
		<?xml version="1.0" ?>
		<report name="Test">
			<package name="a"><class name="a/B"><counter type="LINE" missed="7" covered="1"/></class></package>
			<counter type="BRANCH" missed="5" covered="5"/>
			<counter type="LINE" missed="$2" covered="$3"/>
		</report>
	XML
}
summary() { "$scripts/coverage-summary.sh" new.tsv old.tsv; }

mkdir "$work/project"
cd "$work/project"
refuses "coverage-summary: refuses a run without reports" "no report" summary
report core/a 20 80
report app 10 290
prints "coverage-summary: has a line for each module" "| \`core/a\` | 80.0 % |  |" summary
prints "coverage-summary: weighs the total by lines" "| **All** | 92.5 % |  |" summary
mv new.tsv old.tsv
report core/a 25 75
report feature/b 0 10
prints "coverage-summary: shows a loss" "| \`core/a\` | 75.0 % | -5.0 |" summary
prints "coverage-summary: shows a module without a change" "| \`app\` | 96.7 % | +0.0 |" summary
prints "coverage-summary: a new module has no change" "| \`feature/b\` | 100.0 % |  |" summary
report only/tests 0 0
summary >"$work/table"
has_no_tests() { ! grep "only/tests" "$work/table"; }
passes "coverage-summary: leaves out a module without code" has_no_tests
