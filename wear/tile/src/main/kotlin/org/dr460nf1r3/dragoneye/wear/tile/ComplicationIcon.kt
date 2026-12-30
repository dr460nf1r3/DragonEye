package org.dr460nf1r3.dragoneye.wear.tile

import androidx.annotation.DrawableRes
import org.dr460nf1r3.dragoneye.core.look.R as LookR

/** The [dimmed] one has no large lit area, because the display could burn in. */
internal enum class ComplicationIcon(
    @param:DrawableRes val normal: Int,
    @param:DrawableRes val dimmed: Int = normal,
) {
    EYE(normal = R.drawable.complication_eye, dimmed = R.drawable.complication_eye_outline),
    CHECK(normal = LookR.drawable.look_ok),
    NO_PHONE(normal = R.drawable.complication_no_phone),
}
