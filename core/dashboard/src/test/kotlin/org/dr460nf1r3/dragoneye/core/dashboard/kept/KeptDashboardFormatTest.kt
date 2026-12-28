package org.dr460nf1r3.dragoneye.core.dashboard.kept

import org.dr460nf1r3.dragoneye.testing.fakes.assertFormatIsStable
import org.junit.Test

class KeptDashboardFormatTest {
    @Test
    fun `a dashboard that an older app kept can still be read`() = assertFormatIsStable(KEPT_DASHBOARD)

    @Test
    fun `a dashboard list that an older app kept can still be read`() = assertFormatIsStable(KEPT_DASHBOARD_LIST)
}
