package org.dr460nf1r3.dragoneye.feature.dashboards.event

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import org.dr460nf1r3.dragoneye.core.chart.event.name
import org.dr460nf1r3.dragoneye.core.dashboard.model.ChartEvent
import org.dr460nf1r3.dragoneye.core.ui.layout.ChoiceSheet
import org.dr460nf1r3.dragoneye.core.ui.state.NoticeEffect
import org.dr460nf1r3.dragoneye.core.ui.state.message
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
        ChoiceSheet(onDismiss = { onAction(AnnotationAction.Close) }) {
            when (sheet) {
                is EventSheet.Details -> {
                    EventDetails(
                        details = sheet,
                        zone = zone,
                        onSignIn = onSignIn,
                        onAction = onAction,
                    )
                }

                is EventSheet.Form -> {
                    AnnotationForm(
                        form = sheet,
                        zone = zone,
                        onSignIn = onSignIn,
                        onAction = onAction,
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
    val notice = desk.notice
    NoticeEffect(
        notice = notice,
        text = notice?.text(),
        isFailure = notice is AnnotationNotice.Failed,
        host = snackbars,
        undo = stringResource(R.string.dashboards_undo).takeIf { notice is AnnotationNotice.Created },
        onUndo = { if (notice is AnnotationNotice.Created) onAction(AnnotationAction.Undo(notice.id)) },
        onConsume = { onAction(AnnotationAction.ConsumeNotice) },
    )
}

@Composable
private fun DeleteAnnotationDialog(
    annotation: ChartEvent.Annotation,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(stringResource(R.string.dashboards_annotation_delete_question)) },
        text = { Text(stringResource(R.string.dashboards_annotation_delete_hint, annotation.name())) },
        confirmButton = { Button(onConfirm) { Text(stringResource(R.string.dashboards_delete)) } },
        dismissButton = { TextButton(onCancel) { Text(stringResource(R.string.dashboards_cancel)) } },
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
            stringResource(R.string.dashboards_annotation_failed, message.title, message.explanation)
        }
    }
