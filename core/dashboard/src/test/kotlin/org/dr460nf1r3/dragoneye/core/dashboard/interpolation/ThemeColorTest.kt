package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeColorTest {
    @Test
    fun `replaces only the colors that the app has`() {
        val colors = mapOf("colors.text.primary" to "#fff", "isDark" to "true")
        val text = "\${__theme.colors.text.primary} \${__theme.isDark} \${__theme.shape} \$__theme \${job.isDark}"

        assertEquals("#fff true \${__theme.shape} \$__theme \${job.isDark}", withThemeColors(text, colors::get))
    }
}
