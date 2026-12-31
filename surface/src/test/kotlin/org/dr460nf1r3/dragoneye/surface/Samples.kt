package org.dr460nf1r3.dragoneye.surface

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.IntentFilter
import org.dr460nf1r3.dragoneye.core.alerts.Alert
import org.dr460nf1r3.dragoneye.core.alerts.AlertState
import org.dr460nf1r3.dragoneye.core.alerts.Fingerprint
import org.dr460nf1r3.dragoneye.core.dashboard.model.Calculation
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.FieldRules
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.GridPosition
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelKey
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelReading
import org.dr460nf1r3.dragoneye.core.dashboard.model.QueryOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.ReduceOptions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Thresholds
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableSelection
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.core.surface.SurfaceState
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset

internal val NOW: Instant = Instant.parse("2026-12-27T14:05:00Z")
internal val HOME = SAMPLE_PROFILE.copy(alertmanagerUid = "alertmanager")
internal val OFFICE = HOME.copy(id = ProfileId("office"), name = "Office")
internal val HOME_CPU = WidgetChoice.Stat(HOME.id, dashboard = "nodes", panel = PanelKey("7"))
internal val application: SurfaceApplication get() = RuntimeEnvironment.getApplication() as SurfaceApplication

/** What the file of the surfaces has now. */
internal val stored: SurfaceState
    get() {
        val store = application.graph.surfaceStore()
        return store.state.value
    }

internal fun <T> readBefore(
    value: T,
    age: Duration = Duration.ZERO,
) = Reading(Dated(value, NOW - age))

internal fun alertOf(severity: String): Alert =
    Alert(
        fingerprint = Fingerprint(severity),
        labels = mapOf("alertname" to "PaymentDown", "severity" to severity),
        annotations = emptyMap(),
        state = AlertState.ACTIVE,
        receivers = listOf("default"),
        startedAt = NOW,
        silencedBy = emptyList(),
        generatorUrl = null,
    )

/** The app has the activity of the launcher icon, and this module does not. */
internal fun installLauncherActivity() {
    val activity = ComponentName(application, Activity::class.java)
    val launcher = IntentFilter(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
    with(shadowOf(application.packageManager)) {
        addActivityIfNotPresent(activity)
        addIntentFilterForActivity(activity, launcher)
    }
}

internal fun panelOf(
    key: String,
    title: String,
    content: PanelContent = STAT,
): Panel =
    Panel(
        key = PanelKey(key),
        title = title,
        description = null,
        grid = GRID,
        targets = emptyList(),
        query = QUERY,
        fields = RULES,
        repeat = null,
        scope = VariableSelection(emptyMap()),
        transformations = emptyList(),
        content = content,
    )

/** The panel with one sample for each value. */
internal fun readingOf(
    panel: Panel,
    vararg values: Double,
): PanelReading {
    val frames =
        values.mapIndexed { index, value ->
            val numbers = Column.Numbers(listOf(value))
            val field = Field(name = "node$index", labels = emptyMap(), displayName = null, column = numbers)
            Frame(refId = "A", name = null, fields = listOf(field))
        }
    val range = TimeRange(start = NOW - Duration.ofHours(1), end = NOW)
    return PanelReading(
        panel = panel,
        data = PanelData(frames, errors = emptyMap()),
        zone = ZoneOffset.UTC,
        range = range,
    )
}

private val GRID = GridPosition(x = 0, y = 0, width = 12, height = 8)

private val QUERY = QueryOptions(maxDataPoints = null, minInterval = null, relativeTime = null, timeShift = null)

private val LOAD =
    Thresholds(Thresholds.Mode.ABSOLUTE, listOf(Thresholds.Step(null, "green"), Thresholds.Step(5.0, "red")))

private val RULES = FieldRules(FieldOptions(thresholds = LOAD), overrides = emptyList())

private val STAT =
    PanelContent.Stat(
        reduce =
            ReduceOptions(
                calculation = Calculation.Standard.LAST_NOT_NULL,
                isShowingAllValues = false,
                limit = null,
                fields = null,
            ),
        orientation = PanelContent.Orientation.AUTO,
        textMode = PanelContent.TextMode.AUTO,
        colorMode = PanelContent.Stat.ColorMode.VALUE,
        hasSparkline = false,
    )
