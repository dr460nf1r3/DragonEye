package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.glance.LocalContext
import androidx.glance.layout.Column
import androidx.glance.text.Text
import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.look.Severity
import org.dr460nf1r3.dragoneye.core.surface.StatValue
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.SurfaceContent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScene
import org.dr460nf1r3.dragoneye.core.surface.SurfaceScenes
import org.dr460nf1r3.dragoneye.core.surface.WidgetPlace
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.text.SurfaceText

private const val MOST_READ = 8

/** The values of one stat panel. The area stays neutral, because a panel often has values with different thresholds. */
@Stable
internal class StatWidget : SurfaceWidget<StatValues>() {
    override fun SurfaceScenes.scenesOf(
        widget: Int,
        place: WidgetPlace,
    ): Flow<SurfaceScene<StatValues>> = stat(widget)

    override fun sample(context: Context): SurfaceScene<StatValues> =
        SurfaceScene(
            profile = context.getString(R.string.surface_sample_profile),
            content =
                SurfaceContent.Current(
                    value =
                        StatValues(
                            title = context.getString(R.string.surface_sample_panel),
                            values = listOf(StatValue(name = null, text = "42%", meaning = StatValue.Meaning.OK)),
                        ),
                    readAt = context.surfaces.clock().instant(),
                ),
            destination = null,
        )

    @Composable
    override fun Content(
        scene: SurfaceScene<StatValues>,
        text: SurfaceText,
        target: Intent,
    ) {
        val content = scene.content
        val stat = content.valueOrNull()
        val tone = toneOf(Severity.NEUTRAL.takeIf { content is SurfaceContent.Current })
        val title = stat?.title ?: LocalContext.current.getString(R.string.surface_stat)
        WidgetFrame(tone, description = text.describe(title, stat?.values.orEmpty(), content), target = target) {
            if (content is SurfaceContent.Missing) {
                WidgetMessage(content.reason, text, tone)
            } else if (stat != null) {
                Stat(stat = stat, content = content, text = text, tone = tone)
            }
        }
    }
}

internal fun <T> SurfaceContent<T>.valueOrNull(): T? =
    when (this) {
        is SurfaceContent.Current -> value
        is SurfaceContent.Stale -> value
        is SurfaceContent.Missing -> null
    }

/** TalkBack also reads values without space, but a chart can have more of them than somebody can listen to. */
internal fun SurfaceText.describe(
    title: String,
    all: List<StatValue>,
    content: SurfaceContent<*>,
): String {
    val hidden = all.size - MOST_READ
    val values =
        all.take(MOST_READ).map { listOfNotNull(it.name, it.text).joinToString(" ") } +
            listOfNotNull(hidden.takeIf { it > 0 }?.let(::more))
    val end = if (content is SurfaceContent.Missing) reason(content.reason) else age(content)
    return (listOf(title) + values + listOfNotNull(end)).joinToString()
}

@Composable
internal fun Stat(
    stat: StatValues,
    content: SurfaceContent<StatValues>,
    text: SurfaceText,
    tone: WidgetTone,
) {
    val room = widgetRoom()
    val isOld = content is SurfaceContent.Stale
    val choices = if (room.isRow) text.rowChoices(stat.title, content) else text.cardChoices(stat.title, content)
    val noData = LocalContext.current.getString(R.string.surface_no_data)
    val values = stat.values.ifEmpty { listOf(StatValue(name = null, text = noData, meaning = null)) }
    val largest =
        when {
            stat.values.isEmpty() -> WidgetText.SMALL
            stat.values.size > 1 || room.isRow -> WidgetText.MEDIUM
            else -> WidgetText.HERO
        }
    val arrangement = room.arrange(choices, largest) { step -> room.ruler.lineWidth(values.first().shown(), step) }
    val lines = room.linesFor(values, arrangement, text)
    val hasClock = isOld && arrangement.around.age == null
    WidgetParts(arrangement, tone, isOld = isOld) {
        Column {
            lines.forEachIndexed { index, line ->
                if (line.isNameAbove) {
                    Text(
                        line.name.orEmpty(),
                        style = WidgetText.LABEL.style(tone.content),
                        maxLines = 1,
                    )
                }
                ValueLine(
                    value = line.value.shown(),
                    step = line.step,
                    tone = tone,
                    mark =
                        line.value.meaning
                            ?.takeUnless { isOld }
                            ?.let { severityMark(Severity.valueOf(it.name), tone) },
                    hasClock = hasClock && index == 0,
                    aside = line.name.takeUnless { line.isNameAbove },
                    more = line.more,
                )
            }
        }
    }
}

// A panel can show the names alone.
internal fun StatValue.shown(): String = text ?: name.orEmpty()
