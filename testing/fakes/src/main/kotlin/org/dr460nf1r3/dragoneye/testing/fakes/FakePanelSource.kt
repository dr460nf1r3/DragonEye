package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.PanelSource
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.StoredChart
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice

class FakePanelSource : PanelSource {
    var error: StackError? = null
    var values: StatValues? = StatValues(title = "CPU", values = emptyList())
    var chart: StoredChart? = StoredChart("CPU")

    /** Runs while the answer of the server is on its way. */
    var whileReading: suspend () -> Unit = {}

    /** Each panel that was read, in the order of the calls. */
    val reads = mutableListOf<WidgetChoice.OfPanel>()

    override suspend fun stat(
        profile: Profile,
        choice: WidgetChoice.Stat,
    ): Outcome<StatValues?> = read(choice) { values }

    override suspend fun chart(
        profile: Profile,
        choice: WidgetChoice.Chart,
    ): Outcome<StoredChart?> = read(choice) { chart }

    private suspend fun <T> read(
        choice: WidgetChoice.OfPanel,
        answer: () -> T,
    ): Outcome<T> {
        reads += choice
        whileReading()
        return error.orElse { answer() }
    }
}
