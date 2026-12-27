# Milestone 3: parallel packages

Each package runs in its own cloud session, on its own branch, from the commit that has the contracts. Give a session
the part "For every package" and its own package. It needs nothing else that is not in the repository.

| Package                   | Branch                   | Starts       |
| ------------------------- | ------------------------ | ------------ |
| A. Console                | `feat/query-console`     | at once      |
| B. History, saved queries | `feat/query-history`     | at once      |
| C. Targets and rules      | `feat/targets-and-rules` | at once      |
| D. Stack health           | `feat/stack-health`      | at once      |
| E. Status of the relay    | `feat/relay-status`      | at once      |
| F. Integration            | `feat/query-integration` | after A to E |

A to E share no file, with one exception that has a fixed content (see "The build file of `feature:query`"), so their
branches merge in any order without a conflict.

# For every package

## Read first

`AGENTS.md`, and `docs/spec.md` 4.1, 4.3, 4.5, 5, 6.3, 8 and 9. `feature/history` is the model for a small feature
(view model, screen, preview, screenshot test, entry function), `feature/dashboards` for charts and the time range.

## Skills

Invoke `kotlinsense:kotlin-android-patterns` before Kotlin code, `mobile-design-skills:mobile-design-android` before a
screen, `kotlinsense:kotlin-diagnostics` at the first compiler error and `technical-voice:technical-voice` before the
docs page. The specification wins over a skill: no `!!`, `Outcome` and `StackError` instead of `Result`, motion from
`MaterialTheme.motionScheme`, colours and text styles from the theme only, the look of a severity from `core:ui`.

## Rules

- Test first. The test fails for the correct reason before the code exists.
- Change only the files that the package owns. The contracts in `core` and `data` and the fakes are stable. If one is
  wrong or missing, write the exact request into the report.
- A screen is stateless. The state is a `StateFlow` of a sealed type in a Hilt view model. The active profile comes from
  `ProfileStore`. A feature opens a login only through its callback `onSignIn`.
- Predictive back, edge to edge, compact and expanded width, touch targets of 48 dp, content descriptions.
- An error after the first answer keeps the old content and shows a line above it. `ErrorState` is only for a screen
  that has no content yet.
- Previews end in `Preview`, and the class of the images of `XScreen` is `XScreenScreenshotTest`. `architecture-tests`
  checks both.
- The docs page describes only what exists. Do not add it to `SUMMARY.md`, F does.
- Commit with conventional commits on the branch of the package.

## Builds

```sh
nix develop -c gradle :feature:x:testDebugUnitTest --tests '*Name*'   # while you work
nix develop -c gradle :feature:x:recordRoborazziDebug                  # then look at each image
nix develop -c gradle :feature:x:check :architecture-tests:check       # the proof
nix develop -c jscpd .                                                 # no clone
nix develop -c scripts/check-file-size.sh
```

The new docs page and new files need `git add` before nix sees them. The report has the commands of the proof with the
number of tests, the images that were looked at, the skills, the requests and what is not verified.

## Contracts

| Contract                                                                 | Module        | Use                                                                                                                      |
| ------------------------------------------------------------------------ | ------------- | ------------------------------------------------------------------------------------------------------------------------ |
| `PromqlCompletion.complete(profile, CompletionRequest)`                  | `core:query`  | Entries at the cursor. `CompletionList.insert` gives the new text                                                        |
| `Console.panel`, `Console.run(profile, query, width)`                    | `core:query`  | Panel for `PanelChart` and a flow of `PanelState`                                                                        |
| `ConsoleQuery`                                                           | `core:query`  | Expression, table or graph, period. Also the argument of a link                                                          |
| `QueryLogStore`, `QueryLog`                                              | `core:query`  | History and saved queries of a profile. Changes: `withRun`, `withSaved`, `withoutPast`, `withoutHistory`, `withoutSaved` |
| `TargetSource`, `TargetFilter.accepts`, `byPool`, `TargetPool.count`     | `core:query`  | Targets, filter, pools with counts                                                                                       |
| `RuleSource`, `RuleFilter`, `List<RuleGroup>.filter`, `counts`           | `core:query`  | Rules, filter, counts                                                                                                    |
| `Alert.consoleQuery`, `Rule.consoleQuery`, `Rule.Alerting.alertMatchers` | `core:query`  | Links between the services                                                                                               |
| `StackHealthSource.read(profile)`                                        | `core:health` | State of all services. It never fails, each part is a `Reading`                                                          |
| `StackHealth.problems()`                                                 | `core:health` | What an operator has to look at, as `HealthProblem`                                                                      |
| `RelayStatus`                                                            | `core:health` | The answer of `GET /api/v1/status` of the relay                                                                          |

Hilt provides each contract. The fakes in `testing:fakes` are `FakePromqlCatalog`, `FakeDashboardViewer` (for `Console`),
`FakeQueryLogStore`, `FakeTargetSource`, `FakeRuleSource`, `FakeStackHealthSource`, `FakePrometheusHealthSource` and
`FakeProfileStore`.

The keys exist: `ConsoleKey(query)`, `QueryLogKey`, `TargetsKey(health)`, `RulesKey(search, health)` and
`StackHealthKey`. A feature never imports a key of another feature module.

## The build file of `feature:query` (packages A, B and C)

A, B and C replace `feature/query/build.gradle.kts` with exactly this text, so the three branches have no conflict. Do not
change it, also not if a dependency is unused. The task `projectHealth` thus fails on these branches, and F cleans the
file after the merge. If a dependency is missing, put it in the report and find another way.

```kotlin
plugins {
    id("dragoneye.android.feature")
    id("dragoneye.hilt")
}

android {
    namespace = "org.dr460nf1r3.dragoneye.feature.query"
}

kotlin.compilerOptions.optIn.add("kotlinx.coroutines.ExperimentalCoroutinesApi")

dependencies {
    api(project(":core:alerts"))
    api(project(":core:chart"))
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(project(":core:query"))
    api(project(":core:ui"))
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.material3)
    api(libs.androidx.compose.runtime)
    api(libs.androidx.lifecycle.viewmodel)

    implementation(libs.androidx.compose.animation.core)
    implementation(libs.androidx.compose.runtime.annotation)
    implementation(libs.androidx.compose.runtime.saveable)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.hilt.viewmodel.compose)
    implementation(libs.androidx.lifecycle.common)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.kotlinx.coroutines.core)

    debugRuntimeOnly(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":testing:fakes"))
    testImplementation(project(":testing:screens"))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.core)
}
```

The other files that A, B and C could share are divided:

- Strings: `strings_console.xml` (A), `strings_query_log.xml` (B), `strings_lists.xml` (C) in `res/values`. The names
  start with `console_`, `query_log_`, and `targets_` or `rules_`. Drawables have the same prefixes.
- Test samples and test rules are in the package of each part, and `private` or `internal` with the name of the part.
- A second copy of a component in another branch is not visible to the package. F finds it with jscpd and moves it.

# A. Console editor and results

- Owns `feature/query/src/{main,test}/**/query/console/**`, `navigation/ConsoleEntries.kt`, `strings_console.xml`, its
  drawables and images, `docs/src/query-console.md`.

```kotlin
// feature/query/navigation/ConsoleEntries.kt
fun EntryProviderScope<NavKey>.consoleEntries(navigator: Navigator, onOpenSettings: () -> Unit, onSignIn: () -> Unit)
```

- Fakes: `FakePromqlCatalog`, `FakeDashboardViewer`, `FakeQueryLogStore`, `FakeProfileStore`.
- Editor with the completion under the cursor. Ask again after each change, cancel the call before it, and set
  `isManual` for the button. Show `CompletionList.error` as one line, the functions stay. If the entry `isOpen`, ask again
  directly after the insertion. `CompletionRequest.history` has the expressions of `QueryLog.past`.
- Table or graph with `PanelChart(console.panel(profile, query), data)`. The period has the fixed choices of 15 minutes to
  7 days in this package. F replaces them with the picker of the dashboards.
- `ConsoleKey(query)` runs its query at once. A button opens `QueryLogKey`.
- A run calls `log.update(profile.id) { it.withRun(query, clock.instant()) }` one time for each press. Saving with a name
  uses `withSaved`, and asks before it replaces a query with the same name.
- Tests: view model (run, cancel, a second run stops the first, save, restore after process death, completion of an old
  text does not arrive late), screen (keyboard, completion, TalkBack labels).
- Images: empty, completion open, table, graph, query error, no result, each light and dark, font scale 2, w900dp.

# B. History and saved queries

- Owns `feature/query/src/{main,test}/**/query/log/**`, `navigation/QueryLogEntries.kt`, `strings_query_log.xml`, its
  drawables and images, `docs/src/query-history.md`.

```kotlin
// feature/query/navigation/QueryLogEntries.kt
fun EntryProviderScope<NavKey>.queryLogEntries(navigator: Navigator)
```

- Fakes: `FakeQueryLogStore`, `FakeProfileStore`.
- Two lists. A tap opens `ConsoleKey(ConsoleQuery(expression, mode))` through the navigator, with the default period,
  because the history does not have one.
- Delete of one entry with undo, delete of the whole history after a question. The undo must keep a query that ran in the
  meantime, so it adds the entry again and does not write the old log back.
- Tests: view model, screen (swipe has a custom action for TalkBack). Images: both lists, both empty, light and dark,
  font scale 2.

# C. Targets and rules

- Owns `feature/query/src/{main,test}/**/query/{target,rule}/**`, `navigation/TargetEntries.kt`,
  `navigation/RuleEntries.kt`, `strings_lists.xml`, its drawables and images, `docs/src/targets-and-rules.md`.

```kotlin
// feature/query/navigation/TargetEntries.kt
fun EntryProviderScope<NavKey>.targetEntries(navigator: Navigator, onSignIn: () -> Unit)
// feature/query/navigation/RuleEntries.kt
fun EntryProviderScope<NavKey>.ruleEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
    onOpenAlerts: (List<LabelMatcher>) -> Unit,
)
```

- Fakes: `FakeTargetSource`, `FakeRuleSource`, `FakeProfileStore`.
- Targets: `byPool` with the counts, filter chips from `TargetFilter`, last error in the row.
- Rules: groups, `RuleCounts` as the summary, filter, detail with the expression, the evaluation and the alerts of the
  rule. Two groups can have the same name in two files, so the key of a rule in a list has the file too.
- Actions: "Open in console" opens `ConsoleKey(rule.consoleQuery())`. "Show alerts" calls `onOpenAlerts(alertMatchers())`
  and is there only for a firing rule.
- Tests: view model (refresh, error keeps the old list, the key gives the first filter), screen. Images: target that is
  down, rule with an error, firing rule, empty, error, light and dark, font scale 2.

# D. Stack health

- Owns `feature/health/**` except `navigation/StackHealthKey.kt`, and `docs/src/stack-health.md`. The build file has the
  dependencies of `feature/history` with `core:health`, and `projectHealth` must pass.

```kotlin
// feature/health/navigation/StackHealthEntries.kt
fun EntryProviderScope<NavKey>.stackHealthEntries(
    navigator: Navigator,
    onSignIn: () -> Unit,
    onOpenTargets: () -> Unit, // app opens TargetsKey(health = DOWN)
    onOpenRules: () -> Unit, // app opens RulesKey(health = ERROR)
)
```

- Fakes: `FakeStackHealthSource`, `FakePrometheusHealthSource` (gives a healthy Prometheus for the samples),
  `FakeProfileStore`.
- One card for each service, a service with a problem first. The uptime is the difference between `startedAt` and the
  injected `Clock`.
- `Reading`: `Known` is the value. `NotPermitted` is a quiet line with the reason of the server. `NotConfigured` hides the
  card. `NotAvailable` is a line that says what is missing: Prometheus does not scrape Alertmanager, or the relay is older
  than the app. `Failed` is an error line in its card, never an error screen.
- Tests: view model, screen with each kind of `Reading`. Images: healthy, problems, Viewer without rights, no relay, light
  and dark, font scale 2, w900dp.

# E. Status of the relay

- Owns `relay/**` and `docs/src/relay.md`.
- `GET /api/v1/status` with the access token, as `POST /api/v1/history/query`: 401 for a missing or wrong token, also for
  the webhook secret. The answer is 200 with `RelayStatus` of `core:health` as JSON. `relay/build.gradle.kts` gets
  `implementation(project(":core:health"))`, and section 4.3 permits it already.
- `version` is the version of the build, `startedAt` the start of the process. `lastWebhookAt` is the time of the last
  webhook with the correct secret that the relay stored, from the injected `Clock`, and it is missing if there was none
  since the start. `devices` is not sent, because the relay cannot register a device before milestone 4.
- Tests: the exact JSON text before and after a webhook, a refused webhook does not change the time, 401 for the three
  wrong logins. `stackTest`: the status through the reverse proxy with the token of the stack.

# F. Integration, after A to E

- Owns `app/**`, `docs/src/SUMMARY.md`, `docs/spec.md`, `AGENTS.md`, `feature/query/build.gradle.kts`, and the changes
  below outside the new modules.
- Merge A to E. Run `gradle :feature:query:projectHealth` and remove the unused dependencies. Run jscpd, and move a
  component with two copies into `core:ui`, or a test rule into `testing:screens`.
- `app`: dependencies on `feature:query`, `feature:health`, `data:health`, `core:query` and `core:health` (row `app` of
  section 4.3), the entries, the destinations. `data:prometheus` and `data:health` have the Hilt bindings.
- `feature:alerts`: `AlertLinks` gets `onOpenRule: (Alert) -> Unit`. `app` opens `ConsoleKey(alert.consoleQuery())`, and
  `RulesKey(search = <alertname>)` if it is null. `AlertListKey` gets `matchers: List<LabelMatcher> = emptyList()`, which
  replaces the matchers of the filter when the screen opens.
- `feature:dashboards`: the panel menu gets "Open in console" with
  `onOpenQuery: (expression: String, isGraph: Boolean, window: TimeWindow) -> Unit`, one entry for each target of the
  Prometheus of the profile. `core:dashboard` first needs a public function that gives the expression of a target with the
  dashboard variables replaced. `Interpolation` does it internally. `$__rate_interval` and the other macros stay, because
  the console calculates them for its own period.
- The picker of the time range moves from `feature/dashboards/.../time` to a module that both features may use, and the
  console uses it.
- `core/dashboard/src/stackTest/.../ConsoleStackTest.kt` with the text below, and
  `"stackTestImplementation"(project(":core:query"))` in `core/dashboard/build.gradle.kts`. It passed with this text
  against the test stack.
- Tests: `ScreenGraphTest` opens each new screen with the real object graph, a navigation test for each link.
- Proof: `gradle check`, `with-stack gradle stackTest`, `nix run .#stack-test`, `nix flake check`, both APKs.

```kotlin
package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.flow.last
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.auth.LoginResult
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.core.query.console.Console
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

private const val WIDTH = 1_000

/** The console has no query client of its own, so this proves that its one panel is right for the dashboard engine. */
class ConsoleStackTest {
    private val app = WiredApp()
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `a table has a row for each series at the end of the period`() =
        runTest {
            val data = resultOf(ConsoleQuery("""up{job=~"node|missing"}"""))

            val frame = data.frames.single()
            val values = frame.fields.map { it.column }.filterIsInstance<Column.Numbers>()
            assertEquals(
                listOf(0.0, 1.0),
                values
                    .last()
                    .values
                    .toList()
                    .sortedBy { it },
            )
            assertTrue("${frame.fields.map { it.name }}", frame.fields.any { it.name == "job" })
        }

    @Test
    fun `a graph has the samples of the period`() =
        runTest {
            val expression = "rate(node_cpu_seconds_total[\$__rate_interval])"
            val data = resultOf(ConsoleQuery(expression, ConsoleQuery.Mode.GRAPH))

            assertTrue("${data.errors}", data.errors.isEmpty())
            assertTrue(data.frames.size > 1)
        }

    @Test
    fun `a wrong query gives the message of Prometheus`() =
        runTest {
            val state = stateOf(ConsoleQuery("sum("))

            assertTrue("$state", "parse error" in "$state")
        }

    private suspend fun resultOf(query: ConsoleQuery): PanelData {
        val state = stateOf(query)
        assertTrue("$state", state is PanelState.Ready)
        return (state as PanelState.Ready).data
    }

    private suspend fun stateOf(query: ConsoleQuery): PanelState {
        assertEquals(LoginResult.SignedIn, app.sessions.signInWithToken(profile, TestStack.serviceToken))
        return Console(app.viewer).run(profile, query, WIDTH).last()
    }
}
```
