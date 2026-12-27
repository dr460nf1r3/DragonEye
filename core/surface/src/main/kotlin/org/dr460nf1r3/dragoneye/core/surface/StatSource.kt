package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/** Reads one stat panel. It needs the format of the charts, which is not in this module. */
public fun interface StatSource {
    public suspend fun read(
        profile: Profile,
        choice: WidgetChoice.Stat,
    ): Outcome<StatValues>
}
