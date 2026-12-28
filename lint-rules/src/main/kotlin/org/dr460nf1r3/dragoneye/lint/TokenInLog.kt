package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

class TokenInLog(
    config: Config,
) : Rule(config, "A token or a password in the log gives its reader the session of the user.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val secret = expression.valueArguments.firstNotNullOfOrNull { it.getArgumentExpression()?.findSecret() }
        if (secret != null && expression.isLogCall()) {
            report(Finding(Entity.from(expression), "$secret in a log call. Log the token state, not its value."))
        }
    }

    private fun KtCallExpression.isLogCall(): Boolean {
        val receiver = (parent as? KtQualifiedExpression)?.receiverExpression
        return receiver != this && receiver != null && LOGGER.containsMatchIn(receiver.text)
    }

    private fun KtExpression.findSecret(): String? {
        val names = collectDescendantsOfType<KtNameReferenceExpression>().map { it.getReferencedName() }
        val headers = collectDescendantsOfType<KtStringTemplateExpression>().map { it.text.trim('"') }
        return names.firstOrNull(SECRET_NAME::containsMatchIn)
            ?: headers.firstOrNull { it.equals("authorization", ignoreCase = true) }
    }

    private companion object {
        val LOGGER = Regex("""(\blog|logger)$""", RegexOption.IGNORE_CASE)
        val SECRET_NAME =
            Regex("""(tokens?|authorization|bearer|passwords?|credentials?|secrets?)$""", RegexOption.IGNORE_CASE)
    }
}
