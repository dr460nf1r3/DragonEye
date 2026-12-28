package org.dr460nf1r3.dragoneye.lint

import com.intellij.psi.PsiElement
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtCallExpression
import org.jetbrains.kotlin.psi.KtFile
import org.jetbrains.kotlin.psi.KtFunctionLiteral
import org.jetbrains.kotlin.psi.KtLambdaExpression
import org.jetbrains.kotlin.psi.KtNamedFunction
import org.jetbrains.kotlin.psi.KtQualifiedExpression
import org.jetbrains.kotlin.psi.KtValueArgument
import org.jetbrains.kotlin.psi.psiUtil.collectDescendantsOfType
import org.jetbrains.kotlin.psi.psiUtil.getStrictParentOfType

/** Also looks into the functions of the file that a drawing calls, because the work is only at another place there. */
class AllocationInDraw(
    config: Config,
) : Rule(config, "A drawing runs for each frame, so its new objects make the garbage collector stop an animation.") {
    override fun visitKtFile(file: KtFile) {
        super.visitKtFile(file)
        val functions = file.collectDescendantsOfType<KtNamedFunction>()
        val drawings =
            functions.filter { it.isDrawing() } +
                file.collectDescendantsOfType<KtFunctionLiteral> { it.isDrawing() }
        reachedFrom(drawings, functions)
            .flatMap { it.allocations() }
            .distinct()
            .forEach { call ->
                val name = call.calleeExpression ?: call
                report(Finding(Entity.from(call), "${name.text} in a drawing. $CORRECTION"))
            }
    }

    private fun reachedFrom(
        drawings: List<PsiElement>,
        functions: List<KtNamedFunction>,
    ): Set<PsiElement> {
        val reached = drawings.toMutableSet()
        val next = ArrayDeque(drawings)
        while (next.isNotEmpty()) {
            val called = next.removeFirst().calls().map { it.calleeExpression?.text }
            next += functions.filter { it.name in called && reached.add(it) }
        }
        return reached
    }

    private fun PsiElement.calls(): List<KtCallExpression> = collectDescendantsOfType<KtCallExpression>()

    private fun PsiElement.allocations(): List<KtCallExpression> =
        calls().filter { call ->
            val qualified = call.parent as? KtQualifiedExpression
            call.calleeExpression?.text in ALLOCATIONS || qualified?.run { receiverExpression.text } in FACTORIES
        }

    private fun KtNamedFunction.isDrawing(): Boolean =
        (valueParameters.map { it.typeReference } + receiverTypeReference).any { it?.text in DRAW_SCOPES }

    private fun KtFunctionLiteral.isDrawing(): Boolean {
        val argument = getStrictParentOfType<KtLambdaExpression>()?.parent as? KtValueArgument
        val call = argument?.getStrictParentOfType<KtCallExpression>()
        return argument?.getArgumentName()?.text in DRAW_ARGUMENTS || call?.calleeExpression?.text in DRAW_FUNCTIONS
    }

    private companion object {
        const val CORRECTION = "Make it with the layout or in drawWithCache, so that it is made once for a size."
        val DRAW_SCOPES = setOf("DrawScope", "ContentDrawScope")
        val DRAW_FUNCTIONS = setOf("Canvas", "drawBehind", "drawWithContent", "onDrawBehind", "onDrawWithContent")
        val DRAW_ARGUMENTS = setOf("draw", "onDraw")
        val FACTORIES = setOf("Brush", "PathEffect")
        val ALLOCATIONS =
            setOf(
                "ArrayList",
                "Bitmap",
                "ByteArray",
                "FloatArray",
                "HashMap",
                "HashSet",
                "ImageBitmap",
                "IntArray",
                "LinearGradientShader",
                "List",
                "Paint",
                "Path",
                "RadialGradientShader",
                "ShaderBrush",
                "SolidColor",
                "Stroke",
                "SweepGradientShader",
                "asImageBitmap",
                "associate",
                "associateBy",
                "associateWith",
                "buildList",
                "chunked",
                "createBitmap",
                "distinct",
                "drop",
                "filter",
                "filterIsInstance",
                "filterNot",
                "filterNotNull",
                "flatMap",
                "groupBy",
                "joinToString",
                "listOf",
                "listOfNotNull",
                "map",
                "mapIndexed",
                "mapNotNull",
                "mapOf",
                "mapValues",
                "measure",
                "measureLines",
                "mutableListOf",
                "mutableMapOf",
                "mutableSetOf",
                "partition",
                "reversed",
                "setOf",
                "sorted",
                "sortedBy",
                "sortedByDescending",
                "sortedWith",
                "take",
                "toList",
                "toMap",
                "toMutableList",
                "toSet",
                "windowed",
                "zip",
                "zipWithNext",
            )
    }
}
