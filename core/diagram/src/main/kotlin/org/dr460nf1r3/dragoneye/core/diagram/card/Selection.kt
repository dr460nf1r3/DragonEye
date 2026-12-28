package org.dr460nf1r3.dragoneye.core.diagram.card

import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import org.dr460nf1r3.dragoneye.core.chart.panel.PanelNotice
import org.dr460nf1r3.dragoneye.core.diagram.R
import org.dr460nf1r3.dragoneye.core.ui.status.Severity

/**
 * The element that the user chose. Its [identity] is the same in new data, which a place in the data is not. Each
 * scene finds its own element for it.
 */
@Stable
internal class Selection(
    identity: MutableState<List<String>>,
    name: MutableState<String>,
    lost: MutableState<String?>,
) {
    private var name by name

    /** Empty if nothing is chosen. */
    var identity by identity
        private set

    /** The name of the last choice if new data does not have it. The next choice ends this. */
    var lost by lost
        private set

    fun choose(
        identity: List<String>,
        name: String,
    ) {
        this.identity = identity
        this.name = name
        lost = null
    }

    fun clear() {
        choose(emptyList(), name = "")
    }

    /** Ends the notice about the last choice. */
    fun forget() {
        lost = null
    }

    fun lose() {
        val gone = name
        clear()
        lost = gone
    }
}

@Composable
internal fun rememberSelection(): Selection {
    val identity = rememberSaveable { mutableStateOf(emptyList<String>()) }
    val name = rememberSaveable { mutableStateOf("") }
    val lost = rememberSaveable { mutableStateOf<String?>(null) }
    return remember { Selection(identity, name, lost) }
}

/** Ends the [selection] if the scene has no element for it. */
@Composable
internal fun LoseMissing(
    selection: Selection,
    isFound: Boolean,
) {
    val isLost = selection.identity.isNotEmpty() && !isFound
    SideEffect(isLost) { if (isLost) selection.lose() }
}

/** Says that the element with this [name] is no longer there. */
@Composable
internal fun LostNotice(name: String) {
    PanelNotice(
        text = stringResource(R.string.diagram_lost, name),
        severity = Severity.INFO,
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
    )
}
