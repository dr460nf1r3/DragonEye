package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.surface.StatSource
import org.dr460nf1r3.dragoneye.core.surface.StatValues
import org.dr460nf1r3.dragoneye.core.surface.WidgetChoice

class FakeStatSource : StatSource {
    var error: StackError? = null
    var values: StatValues? = StatValues(title = "CPU", values = emptyList())

    /** Runs while the answer of the server is on its way. */
    var whileReading: suspend () -> Unit = {}

    /** Each panel that was read, in the order of the calls. */
    val reads = mutableListOf<WidgetChoice.Stat>()

    override suspend fun read(
        profile: Profile,
        choice: WidgetChoice.Stat,
    ): Outcome<StatValues?> {
        reads += choice
        whileReading()
        return error.orElse { values }
    }
}
