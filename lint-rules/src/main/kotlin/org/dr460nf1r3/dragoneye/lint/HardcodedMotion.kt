package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

class HardcodedMotion(
    config: Config,
) : Rule(config, "An animation with its own values ignores the motion scheme.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val name = expression.calleeExpression?.text.orEmpty()
        if (name in MOTION_FUNCTIONS) {
            report(Finding(Entity.from(expression), "Hardcoded $name. Use MaterialTheme.motionScheme instead."))
        }
    }

    private companion object {
        val MOTION_FUNCTIONS = setOf("spring", "tween")
    }
}
