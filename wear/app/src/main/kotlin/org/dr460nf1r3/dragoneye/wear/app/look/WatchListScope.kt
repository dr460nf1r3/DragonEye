package org.dr460nf1r3.dragoneye.wear.app.look

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScope
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnItemScrollProgress
import androidx.wear.compose.foundation.lazy.TransformingLazyColumnScope
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.FilledTonalButton
import androidx.wear.compose.material3.ListHeader
import androidx.wear.compose.material3.ListHeaderDefaults
import androidx.wear.compose.material3.ListSubHeader
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.SurfaceTransformation
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.TextDefaults
import androidx.wear.compose.material3.lazy.TransformationSpec
import androidx.wear.compose.material3.lazy.transformedHeight
import org.dr460nf1r3.dragoneye.core.look.Severity

// The edge of a round display cuts a wider line before the user scrolls it to the middle.
private const val TEXT_WIDTH = 0.86f

// A name is nearer to its own alerts than to the ones above it.
private val ProfilePadding =
    PaddingValues(
        start = ButtonDefaults.IconSpacing,
        top = ListHeaderDefaults.ContentPadding.calculateTopPadding(),
        end = ButtonDefaults.IconSpacing,
    )

/** The parts of a screen. Each one follows the round edge and keeps the distance that Wear OS wants from it. */
internal class WatchListScope(
    private val list: TransformingLazyColumnScope,
    private val spec: TransformationSpec,
) {
    /**
     * The first part of a screen. TalkBack reads it as a heading. If it is the result that the user waits for,
     * [isAnnounced] makes TalkBack say it without a touch.
     */
    fun title(
        text: String,
        mark: Severity? = null,
        isAnnounced: Boolean = false,
    ) = list.item(contentType = "title") {
        ListHeader(
            modifier = Modifier.announced(isAnnounced).forHeader(this, spec),
            transformation = SurfaceTransformation(spec),
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                mark?.let { SeverityMark(it) }
                Text(text, textAlign = TextAlign.Center)
            }
        }
    }

    /**
     * The start of the alerts of one profile. TalkBack reads the name and the [lines] as one heading, and says it
     * again when it changes, because a line alone does not say whose it is.
     */
    fun profile(
        name: String,
        lines: List<TextLine>,
    ) = list.item(contentType = "profile") {
        ListHeader(
            modifier =
                Modifier
                    .announced(true)
                    .semantics(mergeDescendants = true) {}
                    .forHeader(this, spec),
            contentColor = MaterialTheme.colorScheme.primary,
            contentPadding = ProfilePadding,
            transformation = SurfaceTransformation(spec),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(name, textAlign = TextAlign.Center)
                lines.forEach { line ->
                    Text(
                        text = line.text,
                        color = line.look.color(),
                        textAlign = TextAlign.Center,
                        style = line.look.style(),
                    )
                }
            }
        }
    }

    /** A heading below the [title]. If it [isInGroup], it is quieter than the name of the [profile] above it. */
    fun section(
        text: String,
        isInGroup: Boolean = false,
    ) = if (isInGroup) {
        list.item(contentType = "minor section") {
            Text(
                text = text,
                modifier = Modifier.semantics { heading() }.forText(this, spec),
                color = TextLook.QUIET.color(),
                textAlign = TextAlign.Center,
                style = TextLook.QUIET.style(),
            )
        }
    } else {
        list.item(contentType = "section") {
            ListSubHeader(
                modifier = Modifier.fillMaxWidth().transformedHeight(this, spec),
                transformation = SurfaceTransformation(spec),
            ) { Text(text) }
        }
    }

    fun text(
        text: String,
        look: TextLook = TextLook.BODY,
        isAnnounced: Boolean = false,
    ) = list.item(contentType = "text") {
        Text(
            text = text,
            modifier = Modifier.announced(isAnnounced).forText(this, spec),
            color = look.color(),
            textAlign = TextAlign.Center,
            style = look.style(),
        )
    }

    fun button(
        label: String,
        hint: String? = null,
        mark: Severity? = null,
        key: Any? = null,
        onClick: () -> Unit,
    ) = list.item(key, contentType = "button") {
        FilledTonalButton(
            onClick = onClick,
            modifier = Modifier.forButton(this, spec),
            secondaryLabel = hint?.let { { Text(it) } },
            icon = mark?.let { { SeverityMark(it) } },
            transformation = SurfaceTransformation(spec),
        ) { Text(label, textAlign = TextAlign.Start) }
    }

    /** Nothing happens on a tap, so it does not look like a button. */
    fun count(
        label: String,
        number: Int,
        mark: Severity,
    ) = list.item(contentType = "count") {
        Row(
            modifier = Modifier.forText(this, spec).semantics(mergeDescendants = true) {},
            horizontalArrangement = Arrangement.spacedBy(ButtonDefaults.IconSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SeverityMark(mark)
            Text(label, Modifier.weight(1f))
            Text("$number", style = MaterialTheme.typography.numeralExtraSmall)
        }
    }
}

/** TalkBack says a change without a touch. */
internal fun Modifier.announced(isAnnounced: Boolean): Modifier =
    semantics { if (isAnnounced) liveRegion = LiveRegionMode.Polite }

@Composable
internal fun Modifier.forHeader(
    item: TransformingLazyColumnItemScope,
    spec: TransformationSpec,
): Modifier =
    with(item) {
        fillMaxWidth()
            .transformedHeight(item, spec)
            .minimumVerticalContentPadding(
                top = ListHeaderDefaults.minimumTopListContentPadding,
                bottom = ListHeaderDefaults.minimumBottomListContentPadding,
            )
    }

@Composable
internal fun Modifier.forButton(
    item: TransformingLazyColumnItemScope,
    spec: TransformationSpec,
): Modifier =
    with(item) {
        fillMaxWidth()
            .transformedHeight(item, spec)
            .minimumVerticalContentPadding(ButtonDefaults.minimumVerticalListContentPadding)
    }

@Composable
internal fun Modifier.forText(
    item: TransformingLazyColumnItemScope,
    spec: TransformationSpec,
): Modifier =
    with(item) {
        fillMaxWidth(TEXT_WIDTH)
            .transformedHeight(item, spec)
            .graphicsLayer { transformBy(spec, scrollProgress) }
            .minimumVerticalContentPadding(
                top = TextDefaults.minimumTopListContentPadding,
                bottom = TextDefaults.minimumBottomListContentPadding,
            )
    }

internal fun GraphicsLayerScope.transformBy(
    spec: TransformationSpec,
    progress: TransformingLazyColumnItemScrollProgress,
) = with(spec) { applyContainerTransformation(progress) }
