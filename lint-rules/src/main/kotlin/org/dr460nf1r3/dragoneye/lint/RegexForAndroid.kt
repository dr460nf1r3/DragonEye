package org.dr460nf1r3.dragoneye.lint

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtTryExpression
import org.jetbrains.kotlin.psi.psiUtil.isAncestor
import org.jetbrains.kotlin.psi.psiUtil.parents

/**
 * No test on the JVM can find these mistakes, because Robolectric also uses the regular expressions of the JVM.
 */
class RegexForAndroid(
    config: Config,
) : Rule(config, "Android reads a regular expression with ICU, which refuses some patterns that the JVM accepts.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val pattern = expression.pattern() ?: return
        val options = expression.optionsNextTo(pattern)
        if ("LITERAL" in options) return
        val text = PatternText.read(pattern)
        val corrections = AndroidRegexReader(text.text).corrections() + correctionsOf(options) + expression.catch(text)
        if (corrections.isNotEmpty()) {
            val message = "Android reads this regular expression in another way. ${corrections.joinToString(" ")}"
            report(Finding(Entity.from(expression), message))
        }
    }

    private fun correctionsOf(options: Set<String>): List<String> =
        listOfNotNull(
            REFUSED_FLAGS.find { it in options }?.let { "Remove the flag $it." },
            "Use RegexOption.IGNORE_CASE, which has the same meaning on Android."
                .takeIf { "CASE_INSENSITIVE" in options && "UNICODE_CASE" !in options },
        )

    private fun KtCallExpression.catch(pattern: PatternText): List<String> =
        if (pattern.isOpen && !isWrongPatternCaught()) {
            listOf("Catch PatternSyntaxException, or use Regex.escape for a text.")
        } else {
            emptyList()
        }

    private fun KtCallExpression.pattern(): KtExpression? {
        val receiver = (parent as? KtQualifiedExpression)?.takeIf { it.selectorExpression == this }?.receiverExpression
        return when (calleeExpression?.text) {
            "Regex" -> firstArgument()
            "compile", "matches" -> if (receiver.isPatternClass()) firstArgument() else null
            "toRegex", "toPattern" -> receiver
            else -> null
        }
    }

    private fun KtCallExpression.firstArgument(): KtExpression? =
        (valueArguments.find { it.getArgumentName()?.text == "pattern" } ?: valueArguments.firstOrNull())
            ?.getArgumentExpression()

    // The library RE2/J has a class with the same name and its own engine.
    private fun KtExpression?.isPatternClass(): Boolean =
        this != null && text.substringAfterLast('.') == "Pattern" &&
            containingKtFile.importDirectives.none { it.importedFqName?.asString() == "com.google.re2j.Pattern" }

    private fun KtCallExpression.optionsNextTo(pattern: KtExpression): Set<String> =
        valueArguments
            .asSequence()
            .mapNotNull { it.getArgumentExpression() }
            .filter { it != pattern }
            .flatMap { it.text.split(OPTION_BORDER) }
            .toSet()

    private fun PsiElement.isWrongPatternCaught(): Boolean =
        parents.filterIsInstance<KtTryExpression>().any { attempt ->
            attempt.tryBlock.isAncestor(this) &&
                attempt.catchClauses.any { it.catchParameter?.typeReference?.text in CAUGHT_TYPES }
        }

    private companion object {
        val REFUSED_FLAGS = listOf("CANON_EQ", "UNICODE_CHARACTER_CLASS")
        val CAUGHT_TYPES = setOf("PatternSyntaxException", "IllegalArgumentException")
        val OPTION_BORDER = Regex("[^A-Z_]+")
    }
}
