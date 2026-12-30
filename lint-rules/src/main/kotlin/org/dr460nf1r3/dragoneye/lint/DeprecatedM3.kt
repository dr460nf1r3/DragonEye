package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config

class DeprecatedM3(
    config: Config,
) : RefusedImport(config, "Material 3 Expressive replaces this component.", REPLACEMENTS.inMaterial3()) {
    override fun messageOf(
        name: String,
        correction: String,
    ): String = "Outdated $name. Use $correction instead."

    private companion object {
        const val MENU_REPLACEMENT = "MenuButton, OverflowMenu or MenuAnchor of core:ui"
        const val SEGMENTED_REPLACEMENT = "ButtonGroup"
        val REPLACEMENTS =
            mapOf(
                "BottomAppBar" to "HorizontalFloatingToolbar",
                "DropdownMenu" to MENU_REPLACEMENT,
                "ExposedDropdownMenuBox" to MENU_REPLACEMENT,
                "MultiChoiceSegmentedButtonRow" to SEGMENTED_REPLACEMENT,
                "SegmentedButton" to SEGMENTED_REPLACEMENT,
                "SingleChoiceSegmentedButtonRow" to SEGMENTED_REPLACEMENT,
            )
    }
}
