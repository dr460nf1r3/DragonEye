package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile

/**
 * Reads the panel of a widget. It needs the format of the charts, which is not in this module. An answer is null if the
 * panel can show a part of a log line or a span, because the file of the surfaces is not encrypted.
 */
public interface PanelSource {
    public suspend fun stat(
        profile: Profile,
        choice: WidgetChoice.Stat,
    ): Outcome<StatValues?>

    public suspend fun chart(
        profile: Profile,
        choice: WidgetChoice.Chart,
    ): Outcome<StoredChart?>
}
