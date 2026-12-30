package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtImportDirective

private const val WEAR_MATERIAL = "androidx.wear.compose.material3"

/** Unlike [RefusedImport], it has no list of names, so it also knows the components of a later version of Material. */
class UnsharedWearComponent(
    config: Config,
) : Rule(config, "Only the package look of the watch app uses Material for the watch.") {
    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val name = importDirective.importedFqName?.asString() ?: return
        if (name != WEAR_MATERIAL && !name.startsWith("$WEAR_MATERIAL.")) return
        report(Finding(Entity.from(importDirective), messageOf(name)))
    }

    private fun messageOf(name: String) =
        "Direct use of ${name.substringAfterLast('.')}. Use a composable of wear.app.look instead, or add one there."
}
