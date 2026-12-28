package org.dr460nf1r3.dragoneye.feature.dashboards.event

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.dashboard.AnnotationEditor
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.finishWrite
import org.dr460nf1r3.dragoneye.core.model.then
import org.dr460nf1r3.dragoneye.feature.dashboards.open.OpenDashboard

/** Runs the changes of the annotations of a [dashboard], and lets its charts read them again. */
internal class AnnotationWriter(
    private val editor: AnnotationEditor,
    private val dashboard: OpenDashboard,
    private val scope: CoroutineScope,
) {
    fun write(
        run: suspend () -> Outcome<AnnotationNotice>,
        tell: (Outcome<AnnotationNotice>) -> Unit,
    ) {
        scope.launch {
            finishWrite {
                val outcome = run()
                tell(outcome)
                if (outcome is Outcome.Success || outcome == Outcome.Failure(StackError.AnswerLost)) {
                    dashboard.noteAnnotationChange()
                }
            }
        }
    }

    suspend fun delete(
        profile: Profile,
        id: Long,
    ): Outcome<AnnotationNotice> = editor.delete(profile, id).then { Outcome.Success(AnnotationNotice.Deleted) }
}

internal val Outcome<AnnotationNotice>.notice: AnnotationNotice
    get() =
        when (this) {
            is Outcome.Success -> value
            is Outcome.Failure -> AnnotationNotice.Failed(error)
        }
