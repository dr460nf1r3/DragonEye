package org.dr460nf1r3.dragoneye.wear.app

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.scrollable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberOverscrollEffect
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.wear.compose.foundation.lazy.TransformingLazyColumn
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnState
import androidx.wear.compose.foundation.lazy.rememberTransformingLazyColumnState
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TitleCard
import androidx.wear.compose.material3.lazy.rememberTransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import org.dr460nf1r3.dragoneye.core.wear.PhoneAnswer
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private const val SAMPLE_CRITICAL = 2
private const val SAMPLE_WARNING = 5

/** Shows if the phone and the watch sync, for the test on a real watch. The alert list replaces it. */
@Composable
internal fun ProofScreen(
    state: ProofState,
    onAsk: () -> Unit,
    modifier: Modifier = Modifier,
    listState: TransformingLazyColumnState = rememberTransformingLazyColumnState(),
    zone: ZoneId = ZoneId.systemDefault(),
) {
    val counts = stringResource(R.string.proof_counts, SAMPLE_CRITICAL, SAMPLE_WARNING)
    val item = state.item?.text(zone) ?: stringResource(R.string.proof_item_missing)
    val answer = state.question.text(zone)
    ScreenScaffold(
        scrollState = listState,
        modifier = modifier,
        edgeButton = { AskButton(listState, isEnabled = state.question != Question.Asked, onClick = onAsk) },
    ) { contentPadding ->
        val spec = rememberTransformationSpec()
        TransformingLazyColumn(state = listState, contentPadding = contentPadding) {
            item {
                ListHeader(Modifier.transformedHeight(this, spec), transformation = SurfaceTransformation(spec)) {
                    Text(stringResource(R.string.proof_title))
                }
            }
            listOf(R.string.proof_sample to counts, R.string.proof_item to item, R.string.proof_answer to answer)
                .forEach { (title, text) ->
                    item(title) {
                        TitleCard(
                            onClick = {},
                            enabled = false,
                            title = { Text(stringResource(title)) },
                            modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                            transformation = SurfaceTransformation(spec),
                        ) { Text(text) }
                    }
                }
        }
    }
}

@Composable
private fun AskButton(
    listState: TransformingLazyColumnState,
    isEnabled: Boolean,
    onClick: () -> Unit,
) {
    EdgeButton(
        onClick = onClick,
        enabled = isEnabled,
        modifier =
            Modifier.scrollable(
                state = listState,
                orientation = Orientation.Vertical,
                reverseDirection = true,
                overscrollEffect = rememberOverscrollEffect(),
            ),
    ) { Text(stringResource(R.string.proof_ask)) }
}

@Composable
private fun Question.text(zone: ZoneId): String =
    when (this) {
        Question.Open -> {
            stringResource(R.string.proof_answer_missing)
        }

        Question.Asked -> {
            stringResource(R.string.proof_asking)
        }

        is Question.Answered -> {
            when (answer) {
                is PhoneAnswer.Written -> answer.proof.text(zone)
                PhoneAnswer.NoPhone -> stringResource(R.string.proof_no_phone)
                is PhoneAnswer.Failed -> stringResource(R.string.proof_failed, answer.code?.toString() ?: "-")
            }
        }
    }

@Composable
private fun SyncProof.text(zone: ZoneId): String {
    val locale = LocalConfiguration.current.locales[0]
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM).withLocale(locale).withZone(zone)
    return stringResource(R.string.proof_written, count, time.format(writtenAt))
}

@Preview(device = "id:wearos_small_round")
@Composable
private fun ProofScreenPreview() {
    val state = ProofState(item = SyncProof(count = 3, writtenAt = Instant.EPOCH))
    MaterialTheme { ProofScreen(state = state, onAsk = {}) }
}
