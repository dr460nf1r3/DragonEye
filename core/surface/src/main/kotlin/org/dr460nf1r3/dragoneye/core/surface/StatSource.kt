package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * Reads one stat panel. It needs the format of the charts, which is not in this module. The values are null if the
 * panel can show a part of a log line or a span, because the file of the surfaces is not encrypted.
 */
public fun interface StatSource {
    public suspend fun read(
        profile: Profile,
        choice: WidgetChoice.Stat,
    ): Outcome<StatValues?>
}
