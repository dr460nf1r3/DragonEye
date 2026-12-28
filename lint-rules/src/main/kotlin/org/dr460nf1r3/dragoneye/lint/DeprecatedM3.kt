package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtImportDirective

class DeprecatedM3(
    config: Config,
) : Rule(config, "Material 3 Expressive replaces this component.") {
    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val name = importDirective.importedFqName?.asString().orEmpty()
        val component = name.removePrefix("androidx.compose.material3.")
        val replacement = REPLACEMENTS[component] ?: return
        if (component != name) {
            report(Finding(Entity.from(importDirective), "Outdated $component. Use $replacement instead."))
        }
    }

    private companion object {
        const val SEGMENTED_REPLACEMENT = "ButtonGroup"
        val REPLACEMENTS =
            mapOf(
                "BottomAppBar" to "HorizontalFloatingToolbar",
                "MultiChoiceSegmentedButtonRow" to SEGMENTED_REPLACEMENT,
                "SegmentedButton" to SEGMENTED_REPLACEMENT,
                "SingleChoiceSegmentedButtonRow" to SEGMENTED_REPLACEMENT,
            )
    }
}
