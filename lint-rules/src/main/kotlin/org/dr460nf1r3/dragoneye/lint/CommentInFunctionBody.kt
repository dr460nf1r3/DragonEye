package org.dr460nf1r3.dragoneye.lint

import com.intellij.psi.PsiComment
import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.kdoc.psi.api.KDoc
import org.jetbrains.kotlin.psi.KtDeclarationWithBody
import org.jetbrains.kotlin.psi.psiUtil.isAncestor
import org.jetbrains.kotlin.psi.psiUtil.parentsWithSelf

class CommentInFunctionBody(
    config: Config,
) : Rule(config, "A comment in a function body explains code that needs a name.") {
    override fun visitComment(comment: PsiComment) {
        super.visitComment(comment)
        if (comment !is KDoc && comment.isInBody()) {
            report(Finding(Entity.from(comment), "Comment in a function body. Extract a named function instead."))
        }
    }

    private fun PsiComment.isInBody(): Boolean =
        parentsWithSelf
            .filterIsInstance<KtDeclarationWithBody>()
            .any { it.bodyExpression?.isAncestor(this) == true }
}
