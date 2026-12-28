package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class HardcodedColorTest {
    private val rule = HardcodedColor(Config.empty)

    @Test
    fun `finds a colour with literal values`() {
        rule.assertFinds(
            "val firing = Color(0xFFB3261E)",
            "val firing = Color(179, 38, 30)",
            "val firing = Color(red = 0.7f, green = 0.1f, blue = 0.1f)",
            correction = "Use a colour role",
        )
    }

    @Test
    fun `accepts a colour role and a colour from data`() {
        rule.assertAccepts(
            "val firing = MaterialTheme.colorScheme.error",
            "fun threshold(argb: Int) = Color(argb)",
        )
    }
}
