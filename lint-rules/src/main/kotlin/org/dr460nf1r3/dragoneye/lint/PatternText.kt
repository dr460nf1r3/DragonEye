package org.dr460nf1r3.dragoneye.lint

import org.jetbrains.kotlin.lexer.KtTokens
import org.jetbrains.kotlin.psi.KtBinaryExpression
import org.jetbrains.kotlin.psi.KtBlockStringTemplateEntry
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtEscapeStringTemplateEntry
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtParenthesizedExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtStringTemplateEntry
import org.jetbrains.kotlin.psi.KtStringTemplateExpression
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/** The text of a pattern as far as its file shows it. */
internal class PatternText private constructor(
    /** Has [VARIABLE_PART] in the place of each part that the file does not show. */
    val text: String,
    /** True if a variable part can have any text, for example one of a server. */
    val isOpen: Boolean,
) {
    private operator fun plus(other: PatternText) = PatternText(text + other.text, isOpen || other.isOpen)

    companion object {
        private val CHECKED_CALLS = listOf("Regex.escape(", "Pattern.quote(")
        private val EMPTY = known("")

        // The constants that led to an expression are in [seen], because a name can also mean a parameter.
        fun read(
            expression: KtExpression,
            seen: Set<KtProperty> = emptySet(),
        ): PatternText =
            when (expression) {
                is KtStringTemplateExpression -> {
                    expression.entries.map { read(it, seen) }.fold(EMPTY, PatternText::plus)
                }

                is KtParenthesizedExpression -> {
                    expression.expression?.let { read(it, seen) } ?: unknown(isOpen = true)
                }

                is KtBinaryExpression -> {
                    sum(expression, seen)
                }

                is KtConstantExpression -> {
                    known(expression.text)
                }

                is KtNameReferenceExpression -> {
                    val constant = expression.constant()?.takeIf { it !in seen }
                    constant?.initializer?.let { read(it, seen + constant) } ?: unknown(isOpen = true)
                }

                else -> {
                    unknown(isOpen = !expression.isChecked())
                }
            }

        private fun read(
            entry: KtStringTemplateEntry,
            seen: Set<KtProperty>,
        ): PatternText =
            if (entry is KtEscapeStringTemplateEntry) {
                known(entry.unescapedValue)
            } else {
                entry.expression?.let { read(it, seen) }
                    ?: if (entry is KtBlockStringTemplateEntry) unknown(isOpen = true) else known(entry.text)
            }

        private fun sum(
            expression: KtBinaryExpression,
            seen: Set<KtProperty>,
        ): PatternText {
            val sides = listOfNotNull(expression.left, expression.right)
            val isSum = expression.operationToken == KtTokens.PLUS
            return if (isSum) sides.map { read(it, seen) }.fold(EMPTY, PatternText::plus) else unknown(isOpen = true)
        }

        private fun known(text: String) = PatternText(text, isOpen = false)

        private fun unknown(isOpen: Boolean) = PatternText(VARIABLE_PART.toString(), isOpen)

        private fun KtNameReferenceExpression.constant(): KtProperty? =
            containingKtFile
                .collectDescendantsOfType<KtProperty> { it.name == getReferencedName() && !it.isVar }
                .singleOrNull()

        // The rule checks the pattern of another expression in its own place.
        private fun KtExpression.isChecked(): Boolean {
            val isPattern = this is KtDotQualifiedExpression && selectorExpression?.text == "pattern"
            return isPattern || CHECKED_CALLS.any { text.startsWith(it) }
        }
    }
}
