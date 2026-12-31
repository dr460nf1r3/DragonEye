package org.dr460nf1r3.dragoneye.feature.logs.surrounding

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewLightDark
import org.dr460nf1r3.dragoneye.core.dashboard.model.toWindow
import org.dr460nf1r3.dragoneye.core.logs.LogLine
import org.dr460nf1r3.dragoneye.core.logs.LogStream
import org.dr460nf1r3.dragoneye.core.logs.surrounding.LinePlace
import org.dr460nf1r3.dragoneye.core.logs.surrounding.SurroundingResult
import org.dr460nf1r3.dragoneye.core.logs.surrounding.name
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.visibleName
import org.dr460nf1r3.dragoneye.core.ui.layout.ScreenTopBar
import org.dr460nf1r3.dragoneye.core.ui.state.EmptyState
import org.dr460nf1r3.dragoneye.core.ui.state.ErrorState
import org.dr460nf1r3.dragoneye.core.ui.state.LoadingState
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.feature.logs.R
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import org.dr460nf1r3.dragoneye.core.ui.R as Common

/** One line in its log: the newer lines of the same stream above it and the older ones below it. */
@Composable
internal fun SurroundingScreen(
    state: SurroundingState,
    zone: ZoneId,
    actions: SurroundingActions,
    modifier: Modifier = Modifier,
) {
    val search = state.toSearch()
    Scaffold(
        topBar = {
            ScreenTopBar(
                title = stringResource(R.string.logs_surrounding),
                subtitle = state.place.stream.title(),
                onBack = actions.onBack,
            ) {
                if (search != null) {
                    IconButton(onClick = { actions.onOpenLogs(search) }) {
                        Icon(
                            painter = painterResource(Common.drawable.ui_browser),
                            contentDescription = stringResource(R.string.logs_surrounding_search),
                        )
                    }
                }
            }
        },
        modifier = modifier,
    ) { insets -> LinesOrState(state = state, zone = zone, actions = actions, insets = insets) }
}

@Composable
private fun LinesOrState(
    state: SurroundingState,
    zone: ZoneId,
    actions: SurroundingActions,
    insets: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val (lines, problem, isWithoutStream) = state.result
    val whole = modifier.padding(insets)
    when {
        problem != null -> {
            ErrorState(error = problem, onRetry = actions.onRetry, onSignIn = actions.onSignIn, modifier = whole)
        }

        isWithoutStream -> {
            EmptyState(
                title = stringResource(R.string.logs_surrounding_no_stream),
                explanation = stringResource(R.string.logs_surrounding_no_stream_hint),
                modifier = whole,
            )
        }

        lines == null -> {
            LoadingState(whole)
        }

        else -> {
            SurroundingList(
                state = state,
                lines = lines,
                zone = zone,
                actions = actions,
                insets = insets,
                modifier = modifier,
            )
        }
    }
}

// What the screen shows, as a query for the log screen.
private fun SurroundingState.toSearch(): LogSearch? =
    result.lines?.run {
        val window = period?.toWindow()
        if (window == null) null else LogSearch(expression = selector, window = window, source = place.source)
    }

// For example "nginx on web-1". A stream can have other labels, and then all of them stand here.
@Composable
@ReadOnlyComposable
private fun LogStream.title(): String {
    val (program, host) = name
    return if (program != null && host != null) {
        stringResource(R.string.logs_surrounding_stream, visibleName(program), visibleName(host))
    } else {
        visibleName(program ?: host ?: labels.entries.joinToString { (name, value) -> "$name=$value" })
    }
}

@PreviewLightDark
@Composable
private fun SurroundingScreenPreview() {
    val line = LogLine(time = Instant.EPOCH, text = "", stream = LogStream(mapOf("job" to "nginx", "host" to "web-1")))
    DragonEyeTheme(isMotionRemoved = false) {
        SurroundingScreen(
            state =
                SurroundingState(
                    place = LinePlace("loki", line),
                    openedAt = Instant.EPOCH,
                    visit = "",
                    result = SurroundingResult(problem = StackError.Unreachable),
                ),
            zone = ZoneOffset.UTC,
            actions = SurroundingActions(),
        )
    }
}
