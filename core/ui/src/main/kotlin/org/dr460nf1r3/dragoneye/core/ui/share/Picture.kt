package org.dr460nf1r3.dragoneye.core.ui.share

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.withTimeoutOrNull
import org.dr460nf1r3.dragoneye.core.ui.R
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import kotlin.time.Duration.Companion.seconds

// The picture is for another screen, so neither the density nor the font size of this phone counts.
private val PICTURE_DENSITY = Density(density = 2.5f, fontScale = 1f)

// A new size is complete after its composition, its layout and the measurement of the list in it.
private const val FRAMES_OF_A_SIZE = 3
private val LONGEST_WAIT = 20.seconds

/**
 * Draws the [content] below its [header] outside of the screen, waits until all of it is there, and gives the picture
 * to [onTake]. It has the colours of the theme. After too long a wait there is no picture.
 */
@Composable
public fun Picture(
    onTake: (ImageBitmap?) -> Unit,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val space = remember { PictureSpace() }
    val layer = rememberGraphicsLayer()
    val drawing = remember { Drawing() }
    val currentOnTake by rememberUpdatedState(onTake)
    LaunchedEffect(space, layer, drawing) {
        val picture =
            withTimeoutOrNull(LONGEST_WAIT) {
                awaitContent(space)
                drawing.awaitNext()
                layer.toImageBitmap()
            }
        currentOnTake(picture)
    }
    CompositionLocalProvider(
        LocalDensity provides PICTURE_DENSITY,
        LocalPictureSpace provides space,
        LocalContentColor provides MaterialTheme.colorScheme.onSurface,
    ) {
        PictureContent(
            space = space,
            header = header,
            content = content,
            modifier =
                modifier
                    .besideScreen()
                    .clearAndSetSemantics {}
                    .drawWithContent {
                        layer.record { this@drawWithContent.drawContent() }
                        drawing.onDrawn()
                    },
        )
    }
}

/** Android draws at a time of its choice, and the picture must not be the one of an older content. */
private class Drawing {
    private val drawn = Channel<Int>(Channel.CONFLATED)
    private var round by mutableIntStateOf(0)

    /** The drawing reads the round, so a new one draws the content again. */
    fun onDrawn() {
        drawn.trySend(round)
    }

    suspend fun awaitNext() {
        val next = round + 1
        round = next
        drawn.receiveAsFlow().first { it == next }
    }
}

private suspend fun awaitContent(space: PictureSpace) {
    do {
        snapshotFlow { space.isWaiting }.first { !it }
        repeat(FRAMES_OF_A_SIZE) { withFrameNanos {} }
    } while (space.isWaiting || space.grow())
}

@Composable
private fun PictureContent(
    space: PictureSpace,
    header: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Column(
        modifier =
            modifier
                .background(MaterialTheme.colorScheme.surface)
                .padding(MaterialTheme.spacing.screenMargin)
                .width(space.size.width),
        verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap),
    ) {
        header()
        Box(Modifier.height(space.size.height), propagateMinConstraints = true) { content() }
        if (space.isCut) {
            Text(
                text = stringResource(R.string.ui_picture_cut),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

// A finger must not reach the picture, so its place is before the start of the screen.
private fun Modifier.besideScreen() =
    layout { measurable, _ ->
        val picture = measurable.measure(Constraints())
        layout(width = 0, height = 0) { picture.place(x = -picture.width, y = 0) }
    }
