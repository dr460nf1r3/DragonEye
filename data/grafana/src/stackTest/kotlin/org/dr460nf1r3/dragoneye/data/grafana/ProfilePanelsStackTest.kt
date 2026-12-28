package org.dr460nf1r3.dragoneye.data.grafana

import kotlinx.coroutines.runBlocking
import org.dr460nf1r3.dragoneye.core.dashboard.model.FlameGraphContent
import org.dr460nf1r3.dragoneye.testing.stack.StackHttp
import org.dr460nf1r3.dragoneye.testing.stack.StackUser
import org.junit.Assert.assertEquals
import org.junit.Test

/** The profiles and the traces of a real Grafana. */
class ProfilePanelsStackTest {
    private val http = StackHttp(StackUser.VIEWER)

    @Test
    fun `a flame graph has its levels, its costs and its names`() =
        runBlocking {
            val panel = stackPanel(http, uid = "dragoneye-profiles", title = "Profile")
            val fields =
                panel
                    .stackData(http)
                    .frames
                    .single()
                    .fields
                    .associate { it.name to it.texts() }

            assertEquals(FlameGraphContent(isGraphOnly = false), panel.content)
            assertEquals(listOf("0", "1", "2", "3", "1"), fields["level"])
            assertEquals(listOf("100", "70", "60", "20", "30"), fields["value"])
            assertEquals(listOf("0", "10", "40", "20", "30"), fields["self"])
            assertEquals(listOf("total", "main", "work", "hash", "idle"), fields["label"])
        }
}
