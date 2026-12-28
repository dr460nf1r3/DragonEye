package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

/** Also finds `animateItem` if one of its specs is missing, because Compose then uses its own spring. */
class HardcodedMotion(
    config: Config,
) : Rule(config, "An animation with its own values ignores the motion scheme.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val name = expression.calleeExpression?.text.orEmpty()
        val message =
            when {
                name in MOTION_FUNCTIONS -> {
                    "Hardcoded $name. Use MaterialTheme.motionScheme instead."
                }

                name == ITEM_FUNCTION && expression.valueArguments.size < ITEM_SPECS -> {
                    "$name without the motion scheme. Use Modifier.itemMotion of core:ui instead."
                }

                else -> {
                    return
                }
            }
        report(Finding(Entity.from(expression), message))
    }

    private companion object {
        val MOTION_FUNCTIONS = setOf("spring", "tween")
        const val ITEM_FUNCTION = "animateItem"

        // One for the way in, one for the place and one for the way out.
        const val ITEM_SPECS = 3
    }
}
