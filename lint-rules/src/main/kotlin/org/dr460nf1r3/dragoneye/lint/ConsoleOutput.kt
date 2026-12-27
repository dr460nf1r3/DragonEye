package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtDotQualifiedExpression
import org.jetbrains.kotlin.psi.KtElement
import org.jetbrains.kotlin.psi.KtImportDirective

class ConsoleOutput(
    config: Config,
) : Rule(config, "Console output has no level and can contain a secret.") {
    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        if (importDirective.importedFqName?.asString() == ANDROID_LOG) {
            reportOutput(importDirective)
        }
    }

    override fun visitDotQualifiedExpression(expression: KtDotQualifiedExpression) {
        super.visitDotQualifiedExpression(expression)
        if (expression.parent !is KtImportDirective && expression.text in CONSOLE_TARGETS) {
            reportOutput(expression)
        }
    }

    override fun visitCallExpression(expression: KtCallExpression) {
        super.visitCallExpression(expression)
        val qualified = expression.parent as? KtDotQualifiedExpression
        val isKotlinFunction = qualified == null || qualified.receiverExpression.text == "kotlin.io"
        if (isKotlinFunction && expression.calleeExpression?.text in PRINT_FUNCTIONS) {
            reportOutput(expression)
        }
    }

    private fun reportOutput(element: KtElement) {
        report(Finding(Entity.from(element), "${element.text} writes to the console. Use the project logger instead."))
    }

    private companion object {
        const val ANDROID_LOG = "android.util.Log"
        val CONSOLE_TARGETS = setOf("System.out", "System.err", ANDROID_LOG)
        val PRINT_FUNCTIONS = setOf("print", "println")
    }
}
