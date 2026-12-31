package org.dr460nf1r3.dragoneye.feature.dashboards.panel

import android.graphics.Bitmap
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.chart.TableControl
import org.dr460nf1r3.dragoneye.core.chart.isTable
import org.dr460nf1r3.dragoneye.core.chart.tableFile
import org.dr460nf1r3.dragoneye.core.dashboard.model.LogsTableContent
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelContent
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.SharedFile
import org.dr460nf1r3.dragoneye.core.ui.layout.Menu
import org.dr460nf1r3.dragoneye.core.ui.share.Picture
import org.dr460nf1r3.dragoneye.core.ui.share.ShareContent
import org.dr460nf1r3.dragoneye.core.ui.share.Sharing
import org.dr460nf1r3.dragoneye.feature.dashboards.R
import org.dr460nf1r3.dragoneye.feature.dashboards.component.PanelAbsence
import org.dr460nf1r3.dragoneye.feature.dashboards.component.absenceOf
import java.io.IOException
import java.io.OutputStream
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import org.dr460nf1r3.dragoneye.core.ui.R as Icons

private const val LONGEST_TITLE = 60
private const val BEST_QUALITY = 100
private val TIME_IN_NAME = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm")

/** What the user can give to another app. */
internal enum class PanelShare(
    val type: String,
    val ending: String,
) {
    IMAGE("image/png", "png"),
    TABLE("text/csv", "csv"),
}

/** Empty for a panel without data, and for one that is a text, a list or a diagram. */
internal val FullScreenPanelState.Content.shares: List<PanelShare>
    get() {
        val isDrawn = panel.content is PanelContent.Chart || panel.content is LogsTableContent
        val isVisible = result.answer != null && snapshot?.absenceOf(panel.key) != PanelAbsence.CONFIDENTIAL
        return when {
            !isDrawn || !isVisible -> emptyList()
            panel.content.isTable -> PanelShare.entries
            else -> listOf(PanelShare.IMAGE)
        }
    }

@Composable
@ReadOnlyComposable
internal fun shareEntries(
    state: FullScreenPanelState.Content,
    onShare: (PanelShare) -> Unit,
): List<Menu.Entry> =
    state.shares.map { share ->
        val label =
            when {
                state.shares.size == 1 -> R.string.dashboards_share
                share == PanelShare.IMAGE -> R.string.dashboards_share_image
                else -> R.string.dashboards_share_table
            }
        Menu.Entry(stringResource(label), onClick = { onShare(share) }, icon = Icons.drawable.ui_share)
    }

/** Prepares what the user asked for in the [sharing], and opens the share sheet. */
@Composable
internal fun PanelSharing(
    sharing: Sharing<PanelShare>,
    state: FullScreenPanelState.Content,
    table: TableControl,
    snackbars: SnackbarHostState,
    onSave: suspend (SharedFile) -> Outcome<String>,
) {
    val scope = rememberCoroutineScope()
    val locale = LocalConfiguration.current.locales[0]
    val failure = stringResource(R.string.dashboards_share_failed)
    val answer = state.result.answer
    val share = sharing.request
    val finish: suspend (PanelShare, SharedFile) -> Unit = { shared, file ->
        val saved = onSave(file)
        if (saved is Outcome.Success) {
            sharing.open(ShareContent.Document(title = file.name, address = saved.value, type = shared.type))
        } else {
            sharing.end()
            scope.launch { snackbars.showSnackbar(failure) }
        }
    }
    if (answer != null && share == PanelShare.IMAGE) {
        Picture(
            onTake = { picture ->
                val name = fileName(title = state.panel.title, readAt = answer.readAt, zone = state.zone, share = share)
                scope.launch { finish(share, SharedFile(name) { picture.writeTo(it) }) }
            },
            header = { PictureHeader(state, answer.readAt) },
        ) { PanelPicture(state, table) }
    }
    LaunchedEffect(share) {
        if (answer != null && share == PanelShare.TABLE) {
            val content =
                tableFile(panel = state.panel, data = answer.data, control = table, locale = locale, zone = state.zone)
            finish(
                share,
                SharedFile(
                    fileName(title = state.panel.title, readAt = answer.readAt, zone = state.zone, share = share),
                    content,
                ),
            )
        }
    }
}

private fun ImageBitmap?.writeTo(output: OutputStream) {
    val isWritten = this?.run { asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, BEST_QUALITY, output) }
    if (isWritten != true) throw IOException("There is no picture of the panel")
}

// The name has the time of the data, because a table has no other place for it.
private fun fileName(
    title: String,
    readAt: Instant,
    zone: ZoneId,
    share: PanelShare,
): String = "${title.take(LONGEST_TITLE)}_${TIME_IN_NAME.format(readAt.atZone(zone))}.${share.ending}"
