package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.ui.test.junit4.v2.createComposeRule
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
import org.dr460nf1r3.dragoneye.testing.fakes.customVariable
import org.dr460nf1r3.dragoneye.testing.fakes.filterVariable
import org.dr460nf1r3.dragoneye.testing.fakes.option
import org.dr460nf1r3.dragoneye.testing.fakes.switchVariable
import org.dr460nf1r3.dragoneye.testing.screens.GERMAN
import org.dr460nf1r3.dragoneye.testing.screens.PHONE
import org.dr460nf1r3.dragoneye.testing.screens.PHONE_DARK
import org.dr460nf1r3.dragoneye.testing.screens.WIDE
import org.dr460nf1r3.dragoneye.testing.screens.press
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
private val ALL = arrayOf(JOB, FAILED, LOADING, switchVariable("debug", isOn = true), FILTERS, HOST, IN_MENU)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = PHONE)
class VariableScreenshotTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    @Config(qualifiers = WIDE)
    fun chips() = sheet("Variables_chips", ALL)

    @Test
    fun chipsOnPhone() = sheet("Variables_chips_phone", arrayOf(LOADING, FAILED))

    @Test
    fun all() = sheet("Variables_all", ALL, "All variables")

    @Test
    @Config(qualifiers = PHONE_DARK)
    fun allDark() = sheet("Variables_all_dark", ALL, "All variables")

    @Test
    @Config(qualifiers = GERMAN + PHONE)
    fun allGerman() = sheet("Variables_all_german", ALL, "Alle Variablen")

    @Test
    @Config(fontScale = 2f)
    fun allLargeFont() = sheet("Variables_all_large_font", ALL, "All variables")

    @Test
    @Config(qualifiers = WIDE)
    fun allWide() = sheet("Variables_all_wide", ALL, "All variables")

    @Test
    fun one() = sheet("Variable_one", arrayOf(JOB), "Job: node")

    @Test
    fun several() = sheet("Variable_several", arrayOf(HOST), "Host: web-1.example, web-2.example +1")

    @Test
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
    fun failed() = sheet("Variable_failed", arrayOf(FAILED), "Disk: sda")

    @Test
    fun refused() = sheet("Variable_refused", arrayOf(REFUSED), "Site: berlin")

    @Test
    fun filterLabel() = sheet("Filter_label", arrayOf(ONE_FILTER), "Add filter")

    @Test
    fun filterOperator() = sheet("Filter_operator", arrayOf(ONE_FILTER), "Add filter", "zone")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun filterOperatorGerman() = sheet("Filter_operator_german", arrayOf(ONE_FILTER), "Filter hinzufügen", "zone")

    @Test
    fun filterValue() = sheet("Filter_value", arrayOf(FILTERS), "job = node")

    @Test
    fun groups() {
        val grouped = filterVariable(hasGroups = true, groups = listOf("zone"))
        sheet("Variable_groups", arrayOf(grouped), "Group by: zone")
    }

    @Test
    fun suggestions() = incomplete("Filter_incomplete", tap = "Add filter")

    @Test
    @Config(qualifiers = GERMAN + PHONE_DARK)
    fun suggestionsGerman() = incomplete("Filter_incomplete_german", tap = "Filter hinzufügen")

    private fun incomplete(
        name: String,
        tap: String,
    ) {
        val bench = VariableBench(filterVariable())
        bench.editor.labels = Outcome.Success(Suggestions(listOf("instance", "job", "zone"), isComplete = false))
        bench.open(compose)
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
