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

    @Test
    fun `finds an item of a list that moves without the motion scheme`() {
        rule.assertFinds(
            "val item = Modifier.animateItem()",
            "val item = Modifier.animateItem(placementSpec = motion.defaultSpatialSpec())",
            "val item = Modifier.animateItem(motion.defaultEffectsSpec(), motion.defaultSpatialSpec())",
            correction = "Use Modifier.itemMotion of core:ui",
        )
    }

    @Test
    fun `accepts an item of a list with a spec for each change`() {
        rule.assertAccepts(
            "val item = Modifier.itemMotion(this)",
            "val item = Modifier.animateItem(effects, spatial, effects)",
            "val item = Modifier.animateItem(fadeInSpec = null, placementSpec = spatial, fadeOutSpec = null)",
        )
    }
}
