package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.performSemanticsAction
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter
import org.dr460nf1r3.dragoneye.core.dashboard.model.LabelFilter.Operator
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.Suggestions
import org.dr460nf1r3.dragoneye.core.dashboard.model.Variable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableProblem
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableTraits
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.ui.state.StableList
import org.dr460nf1r3.dragoneye.core.ui.theme.spacing
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.dr460nf1r3.dragoneye.testing.screens.DocumentationImage
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.press
import org.dr460nf1r3.dragoneye.testing.screens.settle
import org.dr460nf1r3.dragoneye.testing.screens.windowPicture
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val JOB = customVariable("job", listOf("node", "mysql", "grafana", "loki"), label = "Job")
private val HOST =
    customVariable(
        name = "host",
        options = List(12) { "web-${it + 1}.example" },
        chosen = listOf("web-1.example", "web-2.example", "web-3.example"),
        isMulti = true,
        label = "Host",
    )
private val FAILED =
    customVariable("disk", listOf("sda"), label = "Disk")
        .copy(problem = VariableProblem.Failed(StackError.QueryFailed("parse error at char 5")))
private val REFUSED =
    customVariable("site", listOf("berlin"), label = "Site")
        .copy(problem = VariableProblem.Failed(StackError.RegexRefused("/(x+x+)+y/", isSlow = true)))
private val LOADING = customVariable("zone", listOf("eu-west"), label = "Zone").copy(isLoading = true)
private val FILTERS =
    filterVariable(
        LabelFilter("job", Operator.EQUAL, listOf("node")),
        LabelFilter("instance", Operator.ONE_OF, listOf("web-1", "web-2", "web-3")),
        hasGroups = true,
        groups = listOf("zone"),
    )
private val ONE_FILTER = filterVariable(LabelFilter("job", Operator.EQUAL, listOf("node")))
private val IN_MENU =
    customVariable("rate", listOf("1m", "5m")).run {
        val menu = VariableTraits(place = VariableTraits.Place.MENU)
        copy(variable = (variable as Variable.Custom).copy(traits = menu))
    }
private val UNSUPPORTED =
    Variable
        .Unsupported(name = "scope", label = null, isHidden = false, saved = null, typeName = "scopes")
        .let { ResolvedVariable(it, options = emptyList(), VariableValue.Chosen(emptyList())) }
private val ALL = arrayOf(JOB, FAILED, LOADING, switchVariable("debug", isOn = true), FILTERS, HOST, IN_MENU)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class VariableScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun buttons() = buttons("Variables_button")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun buttonsGermanLargeFont() = buttons("Variables_button_german_dark_large_font")

    @Test
    fun all() = list("Variables_all")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun allDark() = list("Variables_all_dark")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun allGerman() = list("Variables_all_german")

    @Test
    @Config(fontScale = 2f)
    fun allLargeFont() = list("Variables_all_large_font")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK, fontScale = 2f)
    fun changedGermanLargeFont() = changed("Variables_changed_german_dark_large_font")

    @Test
    fun changed() = changed("Variables_changed")

    @Test
    @Config(qualifiers = WIDE)
    fun allWide() = list("Variables_all_wide")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun readOnly() {
        VariableBench(*ALL, readOnlyReason = "You can change the values later.").open(compose)
        compose.press("node")
        compose.windowPicture("Variables_read_only_dark")
    }

    @Test
    fun one() = sheet("Variable_one", arrayOf(JOB), "Job: node")

    @Test
    fun several() = sheet("Variable_several", arrayOf(HOST), "Host: web-1.example, web-2.example +1")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun severalDark() = sheet("Variable_several_dark", arrayOf(HOST), "Host: web-1.example, web-2.example +1")

    @Test
    @Config(fontScale = 2f)
    fun severalLargeFont() =
        sheet("Variable_several_large_font", arrayOf(HOST), "Host: web-1.example, web-2.example +1")

    @Test
    fun typed() {
        val variable =
            Variable.Textbox(
                name = "filter",
                label = "Filter",
                isHidden = false,
                saved = null,
                traits = VariableTraits(description = "A regular expression for the name of the host."),
            )
        val typed = ResolvedVariable(variable, emptyList(), VariableValue.Chosen(listOf(option("web-.*"))))
        sheet("Variable_typed", arrayOf(typed), "Filter: web-.*")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun failed() = sheet("Variable_failed", arrayOf(FAILED), "Disk: sda")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun refused() = sheet("Variable_refused", arrayOf(REFUSED), "Site: berlin")

    @Test
    fun filterLabel() = sheet("Filter_label", arrayOf(ONE_FILTER), "job = node", "Add filter")

    @Test
    fun filterOperator() = sheet("Filter_operator", arrayOf(ONE_FILTER), "job = node", "Add filter", "zone")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun filterOperatorGerman() =
        sheet("Filter_operator_german", arrayOf(ONE_FILTER), "job = node", "Filter hinzufügen", "zone")

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun filterValue() = sheet("Filter_value", arrayOf(FILTERS), "filters: 2 filters", "job = node")

    @Test
    fun groups() {
        val grouped = filterVariable(hasGroups = true, groups = listOf("zone"))
        sheet("Variable_groups", arrayOf(grouped), "Group by: zone", "Group by")
    }

    @Test
    @DocumentationImage
    @Config(qualifiers = PHONE_DARK)
    fun suggestions() = incomplete("Filter_incomplete", tap = "Add filter")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun suggestionsGerman() = incomplete("Filter_incomplete_german", tap = "Filter hinzufügen")

    // Only a changed list has the reset.
    private fun changed(name: String) = sheet(name, arrayOf(switchVariable("debug"), JOB, UNSUPPORTED), "node", "debug")

    private fun list(name: String) = sheet(name, ALL, "node")

    // Each one has another state, or a text that does not fit.
    private fun buttons(name: String) {
        val long = customVariable("instance", listOf("very-long-name-of-a-host.example.org:9100"))
        val several = listOf(listOf(JOB, ONE_FILTER), listOf(HOST, FAILED), listOf(LOADING), listOf(long, JOB))
        compose.windowPicture(name) {
            Column(verticalArrangement = Arrangement.spacedBy(MaterialTheme.spacing.itemGap)) {
                several.forEach { VariableButton(StableList(it), onOpen = {}, Modifier.fillMaxWidth()) }
            }
        }
    }

    private fun incomplete(
        name: String,
        tap: String,
    ) {
        val bench = VariableBench(filterVariable())
        bench.editor.labels = Outcome.Success(Suggestions(listOf("instance", "job", "zone"), isComplete = false))
        bench.open(compose)
        compose.onNode(hasClickAction()).performSemanticsAction(SemanticsActions.OnClick)
        compose.settle()
        compose.press(tap)
        compose.windowPicture(name)
    }

    private fun sheet(
        name: String,
        variables: Array<ResolvedVariable>,
        vararg taps: String,
    ) {
        val bench = VariableBench(*variables)
        bench.editor.labels = Outcome.Success(Suggestions(listOf("instance", "job", "zone")))
        bench.editor.values = Outcome.Success(Suggestions(listOf("mysql", "node")))
        bench.open(compose)
        taps.forEach(compose::press)
        compose.windowPicture(name)
    }
}
