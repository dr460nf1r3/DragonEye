package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import org.dr460nf1r3.dragoneye.core.model.Appearance
import org.dr460nf1r3.dragoneye.core.model.AppearanceSettings
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

class FakeAppearanceSettings(
    initial: Appearance = Appearance(),
) : AppearanceSettings {
    /** The error of each update. Null saves it. */
    var failure: StackError? = null

    override val appearance = MutableStateFlow(initial)

    override suspend fun update(change: (Appearance) -> Appearance): Outcome<Unit> =
        failure.orElse { appearance.update(change) }
}
