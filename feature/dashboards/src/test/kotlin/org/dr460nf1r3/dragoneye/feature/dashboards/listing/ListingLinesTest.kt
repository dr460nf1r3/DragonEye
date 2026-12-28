package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
import org.dr460nf1r3.dragoneye.core.ui.status.Severity
import org.junit.Assert.assertEquals
import org.junit.Test

class ListingLinesTest {
    private val job = mapOf("job" to "node")
    private val groups =
        AlertItems(
            sections =
                listOf(
                    AlertItems.Section(job, listOf(FIRING, PENDING)),
                    AlertItems.Section(labels = null, rows = listOf(QUIET)),
                ),
            count = 3,
        ).lines()

    @Test
    fun `only groups have a heading`() {
        val rows = listOf(AlertLine.Alert(FIRING), AlertLine.Alert(PENDING))
        val single = AlertItems(listOf(AlertItems.Section(null, listOf(FIRING, PENDING))), count = 2)

        assertEquals(rows, single.lines().values)
        assertEquals(
            listOf(AlertLine.Group(job)) + rows + AlertLine.Group(null) + AlertLine.Alert(QUIET),
            groups.values,
        )
    }

    @Test
    fun `a heading is not the last line`() {
        assertEquals(listOf(0, 0, 2, 3, 3, 5), (0..5).map(groups::withoutLastHeading))
    }

    @Test
    fun `the last line has the worst state of the others`() {
        val states = (0..5).map(groups::worstAfter)

        assertEquals(listOf(Severity.CRITICAL, Severity.CRITICAL, Severity.WARNING, null, null, null), states)
    }

    @Test
    fun `the others do not include the headings`() {
        assertEquals(listOf(3, 3, 2, 1, 1, 0), (0..5).map(groups::hiddenAfter))
    }
}
