package org.dr460nf1r3.dragoneye.feature.logs

import androidx.lifecycle.SavedStateHandle
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogQuery
import org.dr460nf1r3.dragoneye.core.logs.LogSettings
import org.dr460nf1r3.dragoneye.core.logs.LogSource
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.run.LiveRuns
import org.dr460nf1r3.dragoneye.core.logs.run.LogRuns
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.queryview.KeptQueries
import org.dr460nf1r3.dragoneye.core.queryview.QueryPeriods
import org.dr460nf1r3.dragoneye.feature.logs.editor.LabelSearch
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogLink
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogsKey
import org.dr460nf1r3.dragoneye.feature.logs.read.LogReader
import org.dr460nf1r3.dragoneye.feature.logs.screen.LogsViewModel
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceNetwork
import org.dr460nf1r3.dragoneye.testing.fakes.FakeDeviceZone
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSettingsStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogSource
import org.dr460nf1r3.dragoneye.testing.fakes.FakePrefilledWrites
import org.dr460nf1r3.dragoneye.testing.fakes.FakeProfileStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeQueryLogStore
import org.dr460nf1r3.dragoneye.testing.fakes.FakeSessions
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.own
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

internal val LOGS_NOW: Instant = Instant.parse("2026-12-27T14:30:00Z")
internal val LOGS_PROFILE = SAMPLE_PROFILE.copy(lokiUid = "loki")
internal const val NODE = """{job="node"}"""

/** The view model on top of the fakes. The [source] has one line for each of the last minutes. */
internal class LogsEnvironment(
    lines: Int = 5,
    limit: Int = LogQuery.DEFAULT_LIMIT,
    profile: Profile = LOGS_PROFILE,
) {
    private val clock = Clock.fixed(LOGS_NOW, ZoneOffset.UTC)
    val network = FakeDeviceNetwork()
    val sessions = FakeSessions()
    val profiles = FakeProfileStore(profile)
    val source = FakeLogSource().apply { stored += List(lines, ::lineBefore) }
    val logs = FakeQueryLogStore()
    val settings = FakeLogSettingsStore().apply { settings.value = LogSettings(limit = limit) }

    /** The LogQL of each request for lines. */
    val sent: List<String> get() = source.queries.map { it.expression }

    /** The user changes to another profile, which has the data source `work-loki`. */
    suspend fun activateWork() {
        val work = LOGS_PROFILE.copy(id = ProfileId("work"), lokiUid = "work-loki")
        profiles.save(work)
        profiles.activate(work.id)
    }

    fun open(
        link: LogLink? = null,
        saved: SavedStateHandle = SavedStateHandle(),
        from: LogSource = source,
        threads: CoroutineDispatcher = Dispatchers.Main,
        runs: LogRuns = LogRuns(from, threads),
    ) = LogsViewModel(
        key = LogsKey(link),
        saved = saved,
        own = profiles.own(sessions),
        kept = KeptQueries(logs, clock, FakePrefilledWrites()),
        reader =
            LogReader(
                runs = runs,
                tail = LiveRuns(source = from, runs = runs, network = network, clock = clock, threads = threads),
                periods = QueryPeriods(clock, FakeDeviceZone(ZoneOffset.UTC)),
                store = settings,
                clock = clock,
            ),
        labels = LabelSearch(from),
    )
}

internal fun lineBefore(minutes: Int) =
    LogLine(
        time = LOGS_NOW.minusSeconds(60L * (minutes + 1)),
        text = """level=info msg="line $minutes"""",
        stream = LogStream(mapOf("job" to "node", "level" to "info")),
        metadata = mapOf("request_id" to "req-000$minutes"),
    )
