package org.dr460nf1r3.dragoneye.core.variableview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import org.dr460nf1r3.dragoneye.core.dashboard.model.DashboardView
import org.dr460nf1r3.dragoneye.core.dashboard.model.ResolvedVariable
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableValue
import org.dr460nf1r3.dragoneye.core.ui.layout.StableList
import org.dr460nf1r3.dragoneye.testing.fakes.FakeVariableEditor
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.dr460nf1r3.dragoneye.testing.fakes.snapshot
import org.dr460nf1r3.dragoneye.testing.screens.Themed
import org.dr460nf1r3.dragoneye.testing.screens.settle

private val RESOLVED = snapshot(uid = "node", title = "Node").resolved
private val VIEW =
    DashboardView(
        profile = SAMPLE_PROFILE,
        resolved = RESOLVED,
        window = RESOLVED.dashboard.window,
        refresh = null,
        widths = emptyMap(),
    )

/** The bar and the sheet with the values that the user chose, as a screen has them. */
@Stable
internal class VariableBench(
    private vararg val saved: ResolvedVariable,
) {
    val editor = FakeVariableEditor()
    var retries = 0
        private set
    private var chosen by mutableStateOf(emptyMap<String, VariableValue>())
    private val shown get() = saved.map { it.copy(value = chosen[it.variable.name] ?: it.value) }

    /** Null while the variable has the value of the dashboard. */
    fun chosen(name: String): VariableValue? = chosen[name]

    fun open(compose: ComposeContentTestRule) {
        compose.setContent { Themed { Screen() } }
        compose.settle()
    }

    @Composable
    private fun Screen() {
        val pages = rememberVariablePages()
        Box(Modifier.fillMaxSize()) {
            VariableBar(
                variables = StableList(shown.forUser()),
                onOpen = pages::open,
                onEvent = ::handle,
                contentPadding = PaddingValues(),
                isResettable = chosen.isNotEmpty(),
            )
        }
        VariableSheet(
            pages = pages,
            source = VariableSource(shown.forUser(), sections = emptyMap(), isChanged = chosen.isNotEmpty()),
            lookup = EditorLookup(editor, view = { VIEW }),
            onEvent = ::handle,
            onSignIn = {},
        )
    }

    private fun handle(event: VariableEvent) {
        when (event) {
            is VariableEvent.Choose -> chosen += event.variable.name to event.value
            VariableEvent.Reset -> chosen = emptyMap()
            VariableEvent.Retry -> retries += 1
        }
    }
}
