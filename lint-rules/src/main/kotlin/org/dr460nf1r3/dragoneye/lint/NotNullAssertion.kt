package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtPostfixExpression

class NotNullAssertion(
    config: Config,
) : Rule(config, "A not-null assertion turns a missing value into a crash.") {
    override fun visitPostfixExpression(expression: KtPostfixExpression) {
        super.visitPostfixExpression(expression)
        if (expression.operationToken == KtTokens.EXCLEXCL) {
            val message = "${expression.text} crashes on null. Use a safe call or a typed error instead."
            report(Finding(Entity.from(expression), message))
        }
    }
}
