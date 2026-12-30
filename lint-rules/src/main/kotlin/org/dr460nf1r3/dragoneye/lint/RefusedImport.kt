package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtImportDirective

/** Refuses each import that is a key of [corrections]. An alias does not change the imported name. */
abstract class RefusedImport(
    config: Config,
    description: String,
    private val corrections: Map<String, String>,
) : Rule(config, description) {
    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val name = importDirective.importedFqName?.asString() ?: return
        val correction = corrections[name] ?: return
        report(Finding(Entity.from(importDirective), messageOf(name.substringAfterLast('.'), correction)))
    }

    protected abstract fun messageOf(
        name: String,
        correction: String,
    ): String
}

/** The full names of components of Material for the phone. Those of the watch are in another package. */
internal fun Map<String, String>.inMaterial3(): Map<String, String> = mapKeys { "androidx.compose.material3.${it.key}" }
