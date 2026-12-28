package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression

class HardcodedColor(
    config: Config,
) : Rule(config, "A colour with literal values ignores the theme.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val hasLiteral = expression.valueArguments.any { it.getArgumentExpression() is KtConstantExpression }
        if (hasLiteral && expression.calleeExpression?.text == "Color") {
            report(Finding(Entity.from(expression), "Hardcoded ${expression.text}. Use a colour role instead."))
        }
    }
}
