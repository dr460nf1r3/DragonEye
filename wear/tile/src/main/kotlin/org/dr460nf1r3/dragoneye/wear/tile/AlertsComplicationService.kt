package org.dr460nf1r3.dragoneye.wear.tile

import androidx.wear.watchface.complications.data.ComplicationData
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.datasource.ComplicationRequest
import androidx.wear.watchface.complications.datasource.SuspendingComplicationDataSourceService
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity

private const val PREVIEW_NAME = "DiskFull"
private val PREVIEW_COUNTS = mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 12)

internal class AlertsComplicationService : SuspendingComplicationDataSourceService() {
    override suspend fun onComplicationRequest(request: ComplicationRequest): ComplicationData? =
        alertsComplication(this, request.complicationType, glance().now)

    /** An example for the list of the complications, because the real one can be empty. */
    override fun getPreviewData(type: ComplicationType): ComplicationData? =
        complicationData(type, counted(PREVIEW_COUNTS, PREVIEW_NAME))
}
