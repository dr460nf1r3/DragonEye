package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.event.name
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.dialog.DeletionDialog
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import java.time.ZoneId

/** The sheets, the question and the message of the desk, over the chart of a full screen. */
@Composable
internal fun EventWindows(
    desk: DeskState,
    zone: ZoneId,
    snackbars: SnackbarHostState,
    onSignIn: () -> Unit,
    onAction: (AnnotationAction) -> Unit,
) {
    val sheet = desk.sheet
    if (sheet != null) {
        ChoiceSheet(onDismiss = { onAction(AnnotationAction.Close) }) { onClose ->
            when (sheet) {
                is EventSheet.Details -> {
                    EventDetails(
                        details = sheet,
                        zone = zone,
                        onSignIn = onSignIn,
                        onAction = onAction,
                        onClose = onClose,
                    )
                }

                is EventSheet.Form -> {
                    AnnotationForm(
                        form = sheet,
                        zone = zone,
                        onSignIn = onSignIn,
                        onAction = onAction,
                        onClose = onClose,
                    )
                }
            }
        }
    }
    if (sheet is EventSheet.Details && sheet.asked != null) {
        DeleteAnnotationDialog(
            annotation = sheet.asked,
            onConfirm = { onAction(AnnotationAction.Delete) },
            onCancel = { onAction(AnnotationAction.AskDeletion(null)) },
        )
    }
    AnnotationNoticeEffect(
        notice = desk.notice,
        snackbars = snackbars,
        onUndo = { onAction(AnnotationAction.Undo(it)) },
        onConsume = { onAction(AnnotationAction.ConsumeNotice) },
    )
}

@Composable
private fun DeleteAnnotationDialog(
    annotation: ChartEvent.Annotation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    DeletionDialog(
        title = stringResource(R.string.dashboards_annotation_delete_question),
        text = stringResource(R.string.dashboards_annotation_delete_hint, annotation.name()),
        onDelete = onConfirm,
        onDismiss = onCancel,
    )
}
