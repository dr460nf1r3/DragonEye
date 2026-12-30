package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import androidx.wear.protolayout.DeviceParametersBuilders.DeviceParameters
import androidx.wear.protolayout.DeviceParametersBuilders.SCREEN_SHAPE_ROUND
import androidx.wear.protolayout.LayoutElementBuilders.LayoutElement
import androidx.wear.protolayout.ProtoLayoutScope
import androidx.wear.protolayout.TimelineBuilders.TimelineEntry
import androidx.wear.protolayout.expression.VersionBuilders.VersionInfo
import androidx.wear.protolayout.layout.spacer
import androidx.wear.protolayout.material3.materialScopeWithResources
import androidx.wear.tiles.TileBuilders.Tile
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.model.Dated
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ReadProblem
import org.dr460nf1r3.dragoneye.core.model.Reading
import org.dr460nf1r3.dragoneye.core.wear.PhoneData
import org.dr460nf1r3.dragoneye.core.wear.WatchAlert
import org.dr460nf1r3.dragoneye.core.wear.WatchAlerts
import org.dr460nf1r3.dragoneye.core.wear.WatchContent
import org.dr460nf1r3.dragoneye.core.wear.WatchOverview
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERTS
import java.time.Duration
import java.time.Instant

internal val READ_AT: Instant = Instant.parse("2026-12-27T14:00:00Z")
internal val SEVERAL =
    mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 128, AlertSeverity.INFO to 4, AlertSeverity.OTHER to 1)
internal val NOTHING = watchAlerts(emptyList(), counts = emptyMap()).glance()
internal val COUNTS = watchAlerts(listOf(SAMPLE_WATCH_ALERT)).glance()

private val SIGNED_OUT =
    SAMPLE_WATCH_ALERTS.copy(
        profile = ProfileId("club"),
        isActive = false,
        reading = Reading(problem = ReadProblem.SIGNED_OUT),
    )

/** An alert of one profile, and another profile without a session. */
internal val PART = PhoneData.Alerts(listOf(SAMPLE_WATCH_ALERTS, SIGNED_OUT)).toGlance(READ_AT)

/** What the surfaces show at the [now], with the end of the current data. */
internal fun WatchAlerts.glance(
    now: Instant = READ_AT,
    problem: ReadProblem? = null,
) = PhoneData.Alerts(listOf(copy(reading = reading.copy(problem = problem)))).toGlance(now)

internal fun watchAlerts(
    alerts: List<WatchAlert>?,
    counts: Map<AlertSeverity, Int> = SEVERAL,
) = SAMPLE_WATCH_ALERTS.copy(
    reading =
        Reading(
            last = Dated(WatchContent(counts, alerts?.let { WatchContent.Details(it, it.size) }), READ_AT),
        ),
)

/** A state that does not change by itself. */
internal fun glanceOf(state: WatchState) = Glance(WatchOverview(listOf(state)))

/** What the surfaces show when all data is old. */
internal val Glance.end: WatchOverview get() = later.lastOrNull()?.overview ?: now

/** Longer than data is current. */
internal val LATER: Instant = READ_AT + Duration.ofMinutes(31)

/** The tile, and what the system needs to draw it. */
internal fun Context.tileFor(glance: Glance): Pair<Tile, ProtoLayoutScope> {
    val resources = ProtoLayoutScope()
    lateinit var tile: Tile
    val _: LayoutElement =
        materialScopeWithResources(context = this, protoLayoutScope = resources, deviceConfiguration = device()) {
            tile = alertsTile(this@tileFor, glance)
            spacer()
        }
    return tile to resources
}

/** What the system shows, the entry with the shortest validity first. */
internal fun Tile.entries(): List<TimelineEntry> = checkNotNull(tileTimeline).timelineEntries

internal fun TimelineEntry.root(): LayoutElement = checkNotNull(checkNotNull(layout).root)

private fun Context.device(): DeviceParameters {
    val metrics = resources.displayMetrics
    return DeviceParameters
        .Builder()
        .setScreenWidthDp((metrics.widthPixels / metrics.density).toInt())
        .setScreenHeightDp((metrics.heightPixels / metrics.density).toInt())
        .setScreenDensity(metrics.density)
        .setScreenShape(SCREEN_SHAPE_ROUND)
        .setFontScale(resources.configuration.fontScale)
        .setRendererSchemaVersion(VersionInfo.CURRENT)
        .build()
}
