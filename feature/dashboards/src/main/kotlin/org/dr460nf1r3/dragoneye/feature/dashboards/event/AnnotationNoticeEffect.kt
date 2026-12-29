package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeEffect
import org.dr460nf1r3.dragoneye.core.ui.state.message
import org.dr460nf1r3.dragoneye.feature.dashboards.R

/** Shows the result of a change in the [snackbars]. A new annotation can be taken back there. */
@Composable
internal fun AnnotationNoticeEffect(
    notice: AnnotationNotice?,
    snackbars: SnackbarHostState,
    onUndo: (Long) -> Unit,
    onConsume: () -> Unit,
) {
    NoticeEffect(
        notice = notice,
        text = notice?.text(),
        isFailure = notice is AnnotationNotice.Failed,
        host = snackbars,
        button = stringResource(R.string.dashboards_undo).takeIf { notice is AnnotationNotice.Created },
        onButton = { if (notice is AnnotationNotice.Created) onUndo(notice.id) },
        onConsume = onConsume,
    )
}

@Composable
@ReadOnlyComposable
private fun AnnotationNotice.text(): String =
    when (this) {
        is AnnotationNotice.Created -> {
            stringResource(R.string.dashboards_annotation_created)
        }

        AnnotationNotice.Changed -> {
            stringResource(R.string.dashboards_annotation_changed)
        }

        AnnotationNotice.Deleted -> {
            stringResource(R.string.dashboards_annotation_deleted)
        }

        is AnnotationNotice.Failed -> {
            val message = error.message()
            stringResource(R.string.dashboards_value_and_reason, message.title, message.explanation)
        }
    }
