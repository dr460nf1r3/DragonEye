package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config

class SidewaysScroll(
    config: Config,
) : RefusedImport(
        config,
        "Content that is outside the screen is easy to miss.",
        SCROLLING.associateWith { "ChipRow, or a sheet with the choices below each other" },
    ) {
    override fun messageOf(
        name: String,
        correction: String,
    ): String = "$name hides content outside the screen. Use $correction."

    private companion object {
        val SCROLLING =
            listOf(
                "androidx.compose.foundation.horizontalScroll",
                "androidx.compose.foundation.lazy.LazyRow",
                "org.dr460nf1r3.dragoneye.core.ui.layout.ScrollingChipRow",
            )
    }
}
