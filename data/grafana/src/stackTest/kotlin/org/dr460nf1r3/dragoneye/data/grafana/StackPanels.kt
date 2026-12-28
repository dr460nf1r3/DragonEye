package org.dr460nf1r3.dragoneye.data.grafana

import org.dr460nf1r3.dragoneye.core.auth.ParserThreads
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Panel
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelRequest
import org.dr460nf1r3.dragoneye.core.model.TimeRange
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import java.time.Clock
import java.time.ZoneOffset

/** A panel of the dashboard [uid] in the test stack. */
internal suspend fun stackPanel(
    http: StackHttp,
    uid: String,
    title: String,
): Panel =
    GrafanaDashboardCatalog(http, ParserThreads())
        .load(TestStack.profile, uid)
        .value()
        .rows
        .flatMap { it.panels }
        .single { it.title == title }

internal suspend fun Panel.stackData(http: StackHttp): PanelData {
    val end = Clock.systemUTC().instant()
    val request =
        PanelRequest(
            targets = targets,
            range = TimeRange(start = end.minusSeconds(60), end = end),
            intervalMilliseconds = 1_000,
            maxDataPoints = 60,
            zone = ZoneOffset.UTC,
        )
    return GrafanaPanelQueries(http, ParserThreads()).run(TestStack.profile, request).value()
}

internal fun Field.texts() = List(column.size) { column.cellAt(it).plainText() }
