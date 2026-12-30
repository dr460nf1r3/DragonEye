package org.dr460nf1r3.dragoneye.feature.query.log

import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery.Mode
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.query.log.QueryLog
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.picture
import org.dr460nf1r3.dragoneye.testing.screens.pictureWithText
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

private val NOW = Instant.parse("2026-12-26T14:30:00Z")
private const val RATE = $$"""sum by (instance) (rate(node_cpu_seconds_total{mode!="idle"}[$__rate_interval]))"""
private const val LOGS = """{job="nginx"} |= "error""""
private const val LATENCY =
    "histogram_quantile(0.99, sum by (le, handler) (rate(prometheus_http_request_duration_seconds_bucket[5m])))"
private const val DISKS = """{fstype!~"tmpfs|overlay", mountpoint=~"/|/var/lib/.*"}"""
private const val DISK =
    "node_filesystem_avail_bytes$DISKS / node_filesystem_size_bytes$DISKS * 100 < 10 and " +
        "predict_linear(node_filesystem_avail_bytes$DISKS[6h], 4 * 3600) < 0"

private val pastLogs =
    LoggedQuery.Past(
        QueryLog.Past(
            expression = LOGS,
            mode = null,
            ranAt = NOW.minusSeconds(120_000),
            language = QueryLanguage.LOGQL,
        ),
    )
private val pastNumbers =
    LoggedQuery.Past(
        QueryLog.Past(
            expression = "sum by (job) (rate($LOGS[\$__auto]))",
            mode = Mode.GRAPH,
            ranAt = NOW.minusSeconds(110_000),
            language = QueryLanguage.LOGQL,
        ),
    )
private val savedLogs =
    LoggedQuery.Saved(
        QueryLog.Saved(name = "Errors of nginx", expression = LOGS, mode = null, language = QueryLanguage.LOGQL),
    )

private val FULL =
    QueryLogState.Content(
        profile = HOME.id,
        past =
            listOf(
                past("up == 0", Mode.TABLE, minutesAgo = 4),
                past(RATE, Mode.GRAPH, minutesAgo = 31),
                past(RATE, Mode.TABLE, minutesAgo = 33),
                past(DISK, Mode.TABLE, minutesAgo = 1500),
                pastNumbers,
                pastLogs,
                past("""ALERTS{alertstate="firing"}""", Mode.TABLE, minutesAgo = 30_000),
            ),
        saved =
            listOf(
                saved(name = "CPU by host", expression = RATE, mode = Mode.GRAPH),
                savedLogs,
                saved(name = "Full disks", expression = DISK, mode = Mode.TABLE),
                saved(name = "Latency of the slowest handlers of Prometheus", expression = LATENCY, mode = Mode.GRAPH),
                saved(name = "Targets that are down", expression = "up == 0", mode = Mode.TABLE),
            ),
    )
private val EMPTY = FULL.copy(past = emptyList(), saved = emptyList())

private fun past(
    expression: String,
    mode: Mode,
    minutesAgo: Long,
) = LoggedQuery.Past(QueryLog.Past(expression, mode, NOW - Duration.ofMinutes(minutesAgo)))

private fun saved(
    name: String,
    expression: String,
    mode: Mode,
) = LoggedQuery.Saved(QueryLog.Saved(name, expression, mode))

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class QueryLogScreenScreenshotTest {
    @Test
    fun history() = screen("history")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun historyDark() = screen("history_dark")

    @Test
    @Config(fontScale = 2f)
    fun historyLargeFont() = screen("history_large_font")

    @Test
    fun saved() = screen("saved", shown = ShownList.SAVED)

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun savedDark() = screen("saved_dark", shown = ShownList.SAVED)

    @Test
    @Config(fontScale = 2f)
    fun savedLargeFont() = screen("saved_large_font", shown = ShownList.SAVED)

    @Test
    fun historyEmpty() = screen("history_empty", EMPTY)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun historyEmptyDark() = screen("history_empty_dark", EMPTY)

    @Test
    fun savedEmpty() = screen("saved_empty", EMPTY, ShownList.SAVED)

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun savedEmptyDark() = screen("saved_empty_dark", EMPTY, ShownList.SAVED)

    @Test
    @Config(fontScale = 2f)
    fun savedEmptyLargeFont() = screen("saved_empty_large_font", EMPTY, ShownList.SAVED)

    @Test
    @Config(qualifiers = WIDE)
    fun wide() = screen("wide")

    @Test
    @Config(qualifiers = WIDE)
    fun wideEmpty() = screen("wide_empty", FULL.copy(saved = emptyList()))

    @Test
    fun noProfile() = screen("no_profile", QueryLogState.NoProfile)

    @Test
    fun signedOut() = screen("signed_out", QueryLogState.SignedOut)

    @Test
    fun deleted() {
        val deletion = Deletion(HOME.id, FULL.past.first())
        val state = FULL.copy(past = FULL.past.drop(1), deletion = deletion)
        pictureWithText(name = "Query_log_deleted", text = "Query deleted") {
            QueryLogScreen(state = state, shown = ShownList.PAST, zone = ZoneOffset.UTC, actions = QueryLogActions())
        }
    }

    @Test
    fun question() = picture("Query_log_question") { DeleteHistoryDialog(onConfirm = {}, onCancel = {}) }

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun questionGerman() = picture("Query_log_question_german") { DeleteHistoryDialog(onConfirm = {}, onCancel = {}) }

    private fun screen(
        name: String,
        state: QueryLogState = FULL,
        shown: ShownList = ShownList.PAST,
    ) = picture("Query_log_$name") {
        QueryLogScreen(state = state, shown = shown, zone = ZoneOffset.UTC, actions = QueryLogActions())
    }
}
