package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config

class UnsharedComponent(
    config: Config,
) : RefusedImport(config, "A component of core:ui wraps this component.", SHARED.inMaterial3()) {
    override fun messageOf(
        name: String,
        correction: String,
    ): String = "Direct use of $name. Use $correction of core:ui instead."

    private companion object {
        val SHARED =
            mapOf(
                "MenuButton, OverflowMenu or MenuAnchor" to
                    listOf(
                        "CheckableDropdownMenuItem",
                        "DropdownMenuGroup",
                        "DropdownMenuItem",
                        "DropdownMenuPopup",
                        "SelectableDropdownMenuItem",
                    ),
                "ChoiceSheet" to listOf("ModalBottomSheet"),
                "ListRow, RadioRow, CheckRow or SwitchRow" to listOf("ListItem", "SegmentedListItem"),
                "ScreenTopBar" to
                    listOf(
                        "CenterAlignedTopAppBar",
                        "LargeFlexibleTopAppBar",
                        "LargeTopAppBar",
                        "MediumFlexibleTopAppBar",
                        "MediumTopAppBar",
                        "TopAppBar",
                        "TwoRowsTopAppBar",
                    ),
            ).flatMap { (shared, wrapped) -> wrapped.map { it to shared } }.toMap()
    }
}
