package org.dr460nf1r3.dragoneye.feature.dashboards.listing

import org.dr460nf1r3.dragoneye.core.dashboard.model.AlertItems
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
    fun `all lines are visible if they fit exactly`() {
        assertEquals(5, groups.fittingIn(space = 200, heights = listOf(20, 60, 60, 20, 40), more = 15))
    }

    @Test
    fun `the number of the others needs space too`() {
        assertEquals(2, groups.fittingIn(space = 154, heights = listOf(20, 60, 60, 20), more = 15))
        assertEquals(3, groups.fittingIn(space = 155, heights = listOf(20, 60, 60, 20), more = 15))
    }

    @Test
    fun `a heading is not the last line`() {
        assertEquals(3, groups.fittingIn(space = 180, heights = listOf(20, 60, 60, 20, 40), more = 15))
        assertEquals(0, groups.fittingIn(space = 50, heights = listOf(20, 60), more = 15))
    }

    @Test
    fun `the others do not include the headings`() {
        assertEquals(listOf(3, 3, 2, 1, 1, 0), (0..5).map(groups::hiddenAfter))
    }
}
