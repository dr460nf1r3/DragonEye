package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression

class HardcodedTextStyle(
    config: Config,
) : Rule(config, "Text with its own style ignores the type scale.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val hasFontSize = expression.valueArguments.any { it.getArgumentName()?.text == "fontSize" }
        if (hasFontSize || expression.calleeExpression?.text == "TextStyle") {
            report(Finding(Entity.from(expression), "Hardcoded text style. Use MaterialTheme.typography instead."))
        }
    }
}
