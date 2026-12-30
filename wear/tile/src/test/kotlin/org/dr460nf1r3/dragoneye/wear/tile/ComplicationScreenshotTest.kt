package org.dr460nf1r3.dragoneye.wear.tile

import android.app.Activity
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup.LayoutParams.WRAP_CONTENT
import android.widget.FrameLayout
import android.widget.TextView
import androidx.wear.watchface.complications.data.ComplicationType
import androidx.wear.watchface.complications.rendering.ComplicationDrawable
import androidx.wear.watchface.complications.rendering.ComplicationStyle
import org.dr460nf1r3.dragoneye.core.alerts.AlertSeverity
import org.dr460nf1r3.dragoneye.core.wear.WatchState
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_WATCH_ALERT
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.WATCH_LARGE
import org.dr460nf1r3.dragoneye.testing.screens.watchPicture
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val TIME = "10:09"
private const val TIME_SIZE = 36f

private const val ROUND_FIELD = 68
private const val WIDE_FIELD = 164
private const val WIDE_HEIGHT = 44
private const val DISTANCE = 22
private const val TEXT_SIZE = 12
private const val RING_WIDTH = 4

/**
 * A watch face with the three types of the complication: the wide one at the top, the short one on the left and the
 * ring on the right. The library draws them, but each watch face can do it in another way.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = WATCH_LARGE)
class ComplicationScreenshotTest {
    @Test
    fun `alerts in the three types`() = picture("Complication_alerts", FEW)

    @Test
    fun `alerts on the dimmed display`() = picture("Complication_dimmed", FEW, isDimmed = true)

    @Test
    fun `one critical alert next to many warnings`() =
        picture(
            name = "Complication_many",
            glance =
                watchAlerts(alerts = null, mapOf(AlertSeverity.CRITICAL to 1, AlertSeverity.WARNING to 299)).glance(),
        )

    @Test
    fun `no alert`() = picture("Complication_empty", NOTHING)

    @Test
    fun `old counts`() = picture("Complication_old", watchAlerts(alerts = null, FEW_COUNTS).glance(LATER))

    @Test
    fun `nothing from the phone`() = picture("Complication_missing", glanceOf(WatchState.Missing))

    @Test
    fun `nothing from the phone on the dimmed display`() =
        picture("Complication_missing_dimmed", glanceOf(WatchState.Missing), isDimmed = true)

    @Test
    @Config(qualifiers = GERMAN + WATCH_LARGE)
    fun `four severities in german`() = picture("Complication_german", COUNTS)

    private fun picture(
        name: String,
        glance: Glance,
        isDimmed: Boolean = false,
    ) {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val face = FrameLayout(activity).apply { setBackgroundColor(Color.BLACK) }
        activity.setContentView(face)
        face.addView(time(activity), FrameLayout.LayoutParams(WRAP_CONTENT, WRAP_CONTENT, Gravity.CENTER))
        val density = activity.resources.displayMetrics.density
        Place.entries.forEach { place ->
            val field =
                View(activity).apply {
                    background = drawingOf(activity = activity, type = place.type, glance = glance, isDimmed = isDimmed)
                }
            face.addView(field, place.toParams(density))
        }
        watchPicture(name, face)
    }

    private fun drawingOf(
        activity: Activity,
        type: ComplicationType,
        glance: Glance,
        isDimmed: Boolean,
    ): ComplicationDrawable {
        val density = activity.resources.displayMetrics.density
        val timeline = checkNotNull(alertsComplication(activity, type, glance))
        val data = timeline.timelineEntries.firstOrNull()?.complicationData ?: timeline.defaultComplicationData
        return ComplicationDrawable(activity).apply {
            isInAmbientMode = isDimmed
            isBurnInProtectionOn = isDimmed
            activeStyle.look(density, background = FIELD)
            ambientStyle.look(density, background = Color.BLACK)
            setComplicationData(data, loadDrawablesAsync = false)
            currentTime = READ_AT
        }
    }

    private fun ComplicationStyle.look(
        density: Float,
        background: Int,
    ) {
        backgroundColor = background
        borderStyle = ComplicationStyle.BORDER_STYLE_NONE
        textColor = FACE
        titleColor = FACE
        iconColor = FACE
        textSize = (TEXT_SIZE * density).toInt()
        titleSize = textSize
        rangedValueRingWidth = (RING_WIDTH * density).toInt()
        rangedValueSecondaryColor = background
    }

    private fun time(activity: Activity) =
        TextView(activity).apply {
            text = TIME
            textSize = TIME_SIZE
            gravity = Gravity.CENTER
            includeFontPadding = false
            setTextColor(Color.WHITE)
        }

    private enum class Place(
        val type: ComplicationType,
        val width: Int,
        val height: Int,
        val gravity: Int,
    ) {
        TOP(
            type = ComplicationType.LONG_TEXT,
            width = WIDE_FIELD,
            height = WIDE_HEIGHT,
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL,
        ),
        LEFT(
            type = ComplicationType.SHORT_TEXT,
            width = ROUND_FIELD,
            height = ROUND_FIELD,
            gravity = Gravity.BOTTOM or Gravity.START,
        ),
        RIGHT(
            type = ComplicationType.WEIGHTED_ELEMENTS,
            width = ROUND_FIELD,
            height = ROUND_FIELD,
            gravity = Gravity.BOTTOM or Gravity.END,
        ),
        ;

        fun toParams(density: Float): FrameLayout.LayoutParams {
            val distance = (DISTANCE * density).toInt()
            return FrameLayout
                .LayoutParams((width * density).toInt(), (height * density).toInt(), gravity)
                .apply { setMargins(2 * distance, distance, 2 * distance, distance) }
        }
    }

    private companion object {
        val FACE = Color.parseColor("#D0BCFF")
        val FIELD = Color.parseColor("#1D1B20")
        val FEW_COUNTS = mapOf(AlertSeverity.CRITICAL to 2, AlertSeverity.WARNING to 12)
        val FEW = watchAlerts(listOf(SAMPLE_WATCH_ALERT), FEW_COUNTS).glance()
    }
}
