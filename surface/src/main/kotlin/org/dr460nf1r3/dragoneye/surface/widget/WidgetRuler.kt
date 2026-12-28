package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.graphics.text.LineBreaker
import android.text.Layout
import android.text.StaticLayout
import android.text.TextUtils
import android.text.TextUtils.TruncateAt
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.ceil

/** A widget cannot measure its text in the launcher, so this calculates the space of a text before Glance draws it. */
internal class WidgetRuler(
    context: Context,
) {
    private val density = context.resources.displayMetrics.density
    private val paints = WidgetText.entries.associateWith { it.paint(context) }

    fun width(
        text: String,
        role: WidgetText,
    ): Dp = toDp(ceil(Layout.getDesiredWidth(text, paints.getValue(role))).toInt())

    fun lineHeight(role: WidgetText): Dp = height(text = "0", role = role, width = Dp.Infinity)

    fun height(
        text: String,
        role: WidgetText,
        width: Dp,
    ): Dp = toDp(layoutOf(text, role, width).height)

    /** False also if a line starts within a word, because nobody can read such a text. */
    fun fits(
        text: String,
        role: WidgetText,
        width: Dp,
        lines: Int,
    ): Boolean = areWordsWhole(text, role, width) && layoutOf(text, role, width).lineCount <= lines

    fun areWordsWhole(
        text: String,
        role: WidgetText,
        width: Dp,
    ): Boolean = text.split(' ').all { width(it, role) <= width }

    /** The part of the [text] that a user can see in one line. */
    fun visible(
        text: String,
        role: WidgetText,
        width: Dp,
    ): String = TextUtils.ellipsize(text, paints.getValue(role), width.value * density, TruncateAt.END).toString()

    private fun layoutOf(
        text: String,
        role: WidgetText,
        width: Dp,
    ): Layout {
        val pixels = if (width == Dp.Infinity) Int.MAX_VALUE / 2 else (width.value * density).toInt().coerceAtLeast(1)
        return StaticLayout.Builder
            .obtain(text, 0, text.length, paints.getValue(role), pixels)
            .setBreakStrategy(LineBreaker.BREAK_STRATEGY_HIGH_QUALITY)
            .build()
    }

    private fun toDp(pixels: Int): Dp = (pixels / density).dp
}
