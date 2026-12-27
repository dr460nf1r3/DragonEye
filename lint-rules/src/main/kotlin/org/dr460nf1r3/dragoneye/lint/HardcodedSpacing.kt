package org.dr460nf1r3.dragoneye.lint

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtConstantExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtExpression
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNameReferenceExpression
import org.jetbrains.kotlin.psi.KtProperty
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType

/**
 * Only the space between elements and around them is spacing. The size of an icon, a stroke, a component or a part of a
 * drawing is not, so `size`, `heightIn`, `BorderStroke` and the others stay free.
 */
class HardcodedSpacing(
    config: Config,
) : Rule(config, "A gap or a margin with its own value differs from the same gap on another screen.") {
    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val literal = expression.spacingArguments().firstNotNullOfOrNull { it.findLiteral() } ?: return
        report(Finding(Entity.from(expression), "Hardcoded spacing ${literal.text}. ${correctionFor(literal)}"))
    }

    private fun KtCallExpression.spacingArguments(): List<KtExpression> {
        val isSpacing = calleeExpression?.text in SPACING_FUNCTIONS
        return valueArguments
            .filter { isSpacing || it.isNamedLikeSpacing() }
            .mapNotNull { it.getArgumentExpression() }
    }

    // A nested call has its own finding, and a lambda is the content of a component.
    private fun KtExpression.findLiteral(): KtExpression? =
        collectDescendantsOfType<KtExpression>({ !it.hasOwnFinding() }) { !it.hasOwnFinding() && it.isDp() }
            .firstOrNull()
            ?: referencedLiteral()

    private fun KtExpression.referencedLiteral(): KtExpression? {
        val names =
            collectDescendantsOfType<KtNameReferenceExpression>({ !it.hasOwnFinding() }).map { it.getReferencedName() }
        return containingKtFile
            .collectDescendantsOfType<KtProperty> { it.name in names }
            .firstNotNullOfOrNull { it.initializer?.takeIf(KtExpression::isDp) }
    }

    private companion object {
        val SPACING_FUNCTIONS =
            setOf(
                "PaddingValues",
                "Spacer",
                "absoluteOffset",
                "absolutePadding",
                "offset",
                "padding",
                "spacedBy",
            )
        val NUMBER = Regex("""\d+(\.\d+)?""")
        val PARAMETER_ENDINGS = listOf("padding", "spacing")

        val ROLES =
            mapOf(
                "2" to "Use ListItemDefaults.SegmentedGap or ButtonGroupDefaults.ConnectedSpaceBetween instead.",
                "4" to "Use MaterialTheme.spacing.lineGap instead.",
                "8" to "Use MaterialTheme.spacing.itemGap, headingGap, cardGap, chipGap or iconGap instead.",
                "12" to "Use MaterialTheme.spacing.markGap or chipPadding instead.",
                "16" to "Use MaterialTheme.spacing.cardPadding, partGap or screenMargin instead.",
                "24" to "Use MaterialTheme.spacing.sectionGap, sheetMargin or screenMargin instead.",
            )

        fun KtValueArgument.isNamedLikeSpacing(): Boolean {
            val name = getArgumentName()?.text.orEmpty()
            return PARAMETER_ENDINGS.any { name.endsWith(it, ignoreCase = true) }
        }

        fun PsiElement.hasOwnFinding(): Boolean =
            when (this) {
                is KtLambdaExpression -> true
                is KtCallExpression -> calleeExpression?.text in SPACING_FUNCTIONS
                else -> false
            }

        fun correctionFor(literal: KtExpression): String =
            ROLES[NUMBER.find(literal.text)?.value]
                ?: "No role has this value. Use the nearest role of MaterialTheme.spacing instead."
    }
}

// Nothing at all is not a value of the scale, so zero is permitted.
private fun KtExpression.isDp(): Boolean =
    when (this) {
        is KtDotQualifiedExpression -> selectorExpression?.text == "dp" && receiverExpression.isNumber()
        is KtCallExpression -> calleeExpression?.text == "Dp" && valueArguments.singleOrNull().isNumber()
        else -> false
    }

private fun KtValueArgument?.isNumber(): Boolean = this?.getArgumentExpression()?.isNumber() == true

private fun KtExpression.isNumber(): Boolean =
    this is KtConstantExpression && text.trimEnd('f', 'F').toDoubleOrNull().let { it != null && it != 0.0 }
