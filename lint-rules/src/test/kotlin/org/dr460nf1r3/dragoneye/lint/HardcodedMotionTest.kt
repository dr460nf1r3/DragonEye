package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class HardcodedMotionTest {
    private val rule = HardcodedMotion(Config.empty)

    @Test
    fun `finds an animation with its own values`() {
        rule.assertFinds(
            "val spec = tween<Float>(300)",
            "val spec = spring<Float>(dampingRatio = 0.6f)",
            "val spec = spring<Float>()",
            correction = "Use MaterialTheme.motionScheme",
        )
    }

    @Test
    fun `accepts the motion scheme`() {
        rule.assertAccepts("val spec = MaterialTheme.motionScheme.fastSpatialSpec<Float>()")
    }
}
