package org.dr460nf1r3.dragoneye.wear.tile

import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationDataTimeline
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingTimelineComplicationDataSourceService
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity

private const val PREVIEW_COUNT = 3

internal class AlertsComplicationService : SuspendingTimelineComplicationDataSourceService() {
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationDataTimeline =
        alertsComplication(this, glance())

    /** An example for the list of the complications, because the real one can be empty. */
    override fun getPreviewData(type: ComplicationType): ComplicationData =
        active(mapOf(AlertSeverity.WARNING to PREVIEW_COUNT), isOld = false)
}
