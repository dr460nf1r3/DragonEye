package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboard

/** The result of a change that ended after the user closed its chart. The screen of the [dashboard] shows it. */
internal class AnnotationResults(
    private val dashboard: OpenDashboard,
    editor: AnnotationEditor,
    scope: CoroutineScope,
) {
    private val writer = AnnotationWriter(editor, dashboard, scope)

    val notice: StateFlow<AnnotationNotice?> = dashboard.annotationNotice

    fun undo(id: Long) {
        consume()
        val profile = dashboard.loaded?.profile ?: return
        writer.write(run = { writer.delete(profile, id) }, tell = { dashboard.show(it.notice) })
    }

    fun consume() = dashboard.show(null)
}
