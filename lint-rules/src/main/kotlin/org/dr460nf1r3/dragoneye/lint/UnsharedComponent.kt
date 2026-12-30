package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import dev.detekt.api.config
import org.jetbrains.kotlin.psi.KtImportDirective
import java.nio.file.Path

private const val MATERIAL = "androidx.compose.material3."

/**
 * Refuses each component that is not in the list of parts, so a component that Material adds later is refused too.
 *
 * An exception has the form `feature/alerts/AlertHero.kt: Button, Card`, with the module before the file.
 */
class UnsharedComponent(
    config: Config,
) : Rule(config, "A component that more than one place can use belongs to core:ui.") {
    private val exceptions: List<String> by config(emptyList())

    override fun visitImportDirective(importDirective: KtImportDirective) {
        super.visitImportDirective(importDirective)
        val import = importDirective.importedFqName?.asString() ?: return
        val name = import.substringAfterLast('.')
        val entity = Entity.from(importDirective)
        if (isComponent(import, name) && !isException(entity.location.path, name)) {
            val correction = SHARED[name]?.let { "Use $it of core:ui instead." } ?: "Add a component to core:ui for it."
            report(Finding(entity, "Direct use of $name. $correction"))
        }
    }

    private fun isException(
        path: Path,
        name: String,
    ): Boolean =
        exceptions.any { exception ->
            val (file, names) = exception.split(": ")
            path.fileName.toString() == file.substringAfterLast('/') &&
                path.toString().substringBefore("/src/").endsWith("/" + file.substringBeforeLast('/')) &&
                name in names.split(", ")
        }

    private fun isComponent(
        import: String,
        name: String,
    ): Boolean {
        val isInMaterial = import.startsWith(MATERIAL) && !import.startsWith("${MATERIAL}adaptive.")
        val isType = name.first().isLowerCase() || TYPE.containsMatchIn(name)
        val isUnknown = !isType && name !in PARTS
        return if (isInMaterial) name in SHARED || isUnknown else import in OTHER_COMPONENTS
    }

    private companion object {
        /** They have no size, colour or shape to choose, or a component of a feature is made of them. */
        val PARTS =
            setOf(
                "HorizontalDivider",
                "Icon",
                "IconButton",
                "LinearWavyProgressIndicator",
                "LoadingIndicator",
                "MaterialTheme",
                "ProvideTextStyle",
                "Scaffold",
                "SnackbarHost",
                "Surface",
                "Text",
                "VerticalDivider",
            )

        /** The names of the types that a component takes or returns, and of the values of the composition. */
        val TYPE =
            Regex(
                "^(Local|Experimental)|" +
                    "(Behavior|Colors|Defaults|Duration|Elevation|Position|Result|Scheme|Shapes|State|Value)$|" +
                    "^Typography$",
            )

        /** They have the same purpose as a component of Material. */
        val OTHER_COMPONENTS =
            setOf(
                "androidx.compose.foundation.text.BasicSecureTextField",
                "androidx.compose.foundation.text.BasicTextField",
                "androidx.compose.ui.window.Dialog",
                "androidx.compose.ui.window.Popup",
            )

        val SHARED =
            mapOf(
                "ActionChip" to listOf("AssistChip", "SuggestionChip"),
                "AddButton" to listOf("ExtendedFloatingActionButton", "FloatingActionButton"),
                "BarTextButton or EdgeTextButton" to listOf("TextButton"),
                "CheckRow" to listOf("Checkbox"),
                "ChoiceChip or MenuChip" to listOf("ElevatedFilterChip", "FilterChip"),
                "ChoiceSheet" to listOf("ModalBottomSheet"),
                "ConnectedChoice or MultiChoice" to listOf("ButtonGroup", "ToggleButton"),
                "ContentCard" to listOf("Card", "ElevatedCard", "OutlinedCard"),
                "DateDialog or DateRangeDialog" to listOf("DatePicker", "DatePickerDialog", "DateRangePicker"),
                "InputField, SecretInputField or SearchField" to
                    listOf(
                        "BasicSecureTextField",
                        "BasicTextField",
                        "OutlinedSecureTextField",
                        "OutlinedTextField",
                        "SecureTextField",
                        "TextField",
                    ),
                "ListRow, RadioRow, CheckRow or SwitchRow" to listOf("ListItem", "SegmentedListItem"),
                "MainButton, FirstButton, SecondButton, OtherButton or NoticeButton" to
                    listOf("Button", "ElevatedButton", "FilledTonalButton", "OutlinedButton"),
                "MenuButton, OverflowMenu or MenuAnchor" to
                    listOf(
                        "CheckableDropdownMenuItem",
                        "DropdownMenuGroup",
                        "DropdownMenuItem",
                        "DropdownMenuPopup",
                        "SelectableDropdownMenuItem",
                    ),
                "QuestionDialog or DeletionDialog" to listOf("AlertDialog", "BasicAlertDialog"),
                "RadioRow" to listOf("RadioButton"),
                "RefreshBox or RefreshList" to listOf("PullToRefreshBox"),
                "RemovableChip" to listOf("InputChip"),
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
                "SplitButton" to listOf("SplitButtonLayout"),
                "SwipeRow" to listOf("SwipeToDismissBox"),
                "SwitchRow" to listOf("Switch"),
                "TimeDialog" to listOf("TimePicker", "TimePickerDialog"),
                "rememberBarScroll or rememberHidingBarScroll" to listOf("TopAppBarDefaults"),
            ).flatMap { (shared, wrapped) -> wrapped.map { it to shared } }.toMap()
    }
}
