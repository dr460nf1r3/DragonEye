package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class HardcodedTextStyleTest {
    private val rule = HardcodedTextStyle(Config.empty)

    @Test
    fun `finds text with its own style`() {
        rule.assertFinds(
            "fun title() = Text(\"CPU\", fontSize = 20.sp)",
            "val style = TextStyle(color = Color.Red)",
            "fun style(base: TextStyle) = base.copy(fontSize = 20.sp)",
            correction = "Use MaterialTheme.typography",
        )
    }

    @Test
    fun `accepts a style of the theme`() {
        rule.assertAccepts(
            "fun title() = Text(\"CPU\", style = MaterialTheme.typography.titleLarge)",
            "fun title(style: TextStyle) = Text(\"CPU\", style = style)",
        )
    }
}
