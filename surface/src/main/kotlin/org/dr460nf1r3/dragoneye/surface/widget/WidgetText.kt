package org.dr460nf1r3.dragoneye.surface.widget

import android.content.Context
import android.graphics.Typeface
import android.text.TextPaint
import android.util.TypedValue
import androidx.compose.material3.Typography
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import androidx.compose.ui.text.TextStyle as MaterialStyle

private val TYPE = Typography()

/** The type scale of the widgets, from the largest role to the smallest one. */
internal enum class WidgetText(
    private val material: MaterialStyle,
    private val weight: FontWeight,
) {
    HERO(TYPE.displayMedium, FontWeight.Bold),
    LARGE(TYPE.headlineLarge, FontWeight.Bold),
    MEDIUM(TYPE.headlineSmall, FontWeight.Bold),
    SMALL(TYPE.titleMedium, FontWeight.Bold),
    TITLE(TYPE.titleSmall, FontWeight.Medium),
    LABEL(TYPE.bodySmall, FontWeight.Normal),
    ;

    fun style(color: ColorProvider): TextStyle =
        TextStyle(color = color, fontSize = material.fontSize, fontWeight = weight)

    /** The launcher draws the text with the font and the font size of the phone, which are also the ones of the app. */
    fun paint(context: Context): TextPaint =
        TextPaint().also { paint ->
            val metrics = context.resources.displayMetrics
            paint.textSize = TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, material.fontSize.value, metrics)
            paint.typeface = if (weight == FontWeight.Normal) Typeface.DEFAULT else Typeface.DEFAULT_BOLD
        }

    companion object {
        /** The roles that a value can have. */
        val STEPS: List<WidgetText> = entries - TITLE
    }
}
