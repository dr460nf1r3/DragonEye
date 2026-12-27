#!/usr/bin/env bash
source "$(dirname "$0")/test-lib.sh"

catalog=gradle/libs.versions.toml
detekt=build-logic/src/main/kotlin/dragoneye.detekt.gradle.kts

# broken <file> <sed expression> gives the check a copy of the repository with one defect.
broken() {
	defect "$1" "$2" renovate.json "$catalog" build-logic/src lint-rules/build.gradle.kts || return
	"$scripts/check-renovate.sh" "$work/copy"
}

passes "check-renovate: accepts the configuration" "$scripts/check-renovate.sh" "$scripts/.."
refuses "check-renovate: refuses automerge for everything" "only one rule" \
	broken renovate.json '0,/{/ s//{ "automerge": true,/'
refuses "check-renovate: refuses a preset that merges" "only one rule" \
	broken renovate.json 's/":semanticCommits"/&, ":automergeDigest"/'
refuses "check-renovate: refuses automerge for the actions" "only one rule" \
	broken renovate.json '/"github-actions"/,/}/ s/"automerge": false/"automerge": true/'
refuses "check-renovate: refuses automerge for each manager" "only one rule" \
	broken renovate.json '0,/"matchManagers": \["gradle"\],/ s///'
refuses "check-renovate: refuses a security update without a review" "vulnerabilityAlerts" \
	broken renovate.json '/"vulnerabilityAlerts": {/,/}/ s/"automerge": false/"enabled": true/'
refuses "check-renovate: refuses a new release on its first day" "minimumReleaseAge" \
	broken renovate.json 's/"minimumReleaseAge": .*/"minimumReleaseAge": "0 days",/'
refuses "check-renovate: refuses a library that has no minimum age" "minimumReleaseAge" \
	broken renovate.json '0,/"automerge": true/ s//&, "minimumReleaseAge": null/'

refuses "check-renovate: refuses a new Gradle plugin that merges" "org.example:plugin" \
	broken "$catalog" '/^\[libraries\]/ a gradle-new = { module = "org.example:plugin", version.ref = "okio" }'
refuses "check-renovate: refuses a library with the version of a plugin" "org.example:library" \
	broken "$catalog" '/^\[libraries\]/ a new = { module = "org.example:library", version.ref = "agp" }'
refuses "check-renovate: refuses a new detekt plugin that merges" "com.google.re2j:re2j" \
	broken "$detekt" 's/^    detektPlugins(library("compose-rules-detekt"))/&\n    detektPlugins(library("re2j"))/'
refuses "check-renovate: refuses a new plugin of a module that merges" "com.google.re2j:re2j" \
	broken lint-rules/build.gradle.kts 's/^    detektPlugins(.*/&\n    detektPlugins(libs.re2j)/'
refuses "check-renovate: refuses the plugins table" "[plugins]" \
	broken "$catalog" '$ a [plugins]\nnew = { id = "org.example", version.ref = "agp" }'
