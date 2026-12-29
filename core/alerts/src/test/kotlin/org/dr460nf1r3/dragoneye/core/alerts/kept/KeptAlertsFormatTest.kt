package org.dr460nf1r3.dragoneye.core.alerts.kept

import org.dr460nf1r3.dragoneye.testing.fakes.assertFormatIsStable
import org.junit.Test

class KeptAlertsFormatTest {
    @Test
    fun `alerts that an older app kept can still be read`() = assertFormatIsStable(KEPT_ALERTS)

    @Test
    fun `silences that an older app kept can still be read`() = assertFormatIsStable(KEPT_SILENCES)
}
