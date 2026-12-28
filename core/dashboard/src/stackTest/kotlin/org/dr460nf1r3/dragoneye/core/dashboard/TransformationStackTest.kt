package org.dr460nf1r3.dragoneye.core.dashboard

import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.dashboard.fields.cellAt
import org.dr460nf1r3.dragoneye.core.dashboard.fields.plainText
import org.dr460nf1r3.dragoneye.core.dashboard.fields.sourceName
import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.dashboard.model.Field
import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelState
import org.dr460nf1r3.dragoneye.core.model.LoginMethod
import org.dr460nf1r3.dragoneye.testing.stack.TestStack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Grafana answers with the fixed rows of its data source TestData, and the app transforms them. */
class TransformationStackTest {
    private val profile = TestStack.profile.copy(login = LoginMethod.ServiceAccount)

    @Test
    fun `the app transforms the answers of another data source`() =
        runTest {
            val data =
                shownStates().mapValues { (_, state) -> dataOf(state) }
            val sorted = listOf("region: south north north south", "product: pear apple pear apple", "Sold: 12 10 7 4")
            val expected =
                mapOf(
                    "Sorted and named" to sorted,
                    "Grouped by product" to
                        listOf("product: apple pear plum", "units (sum): 14 19 3", "units (max): 10 12 3"),
                    "Joined with the stock" to
                        listOf(
                            "product: apple apple pear pear",
                            "region: north south north south",
                            "units: 10 4 7 12",
                            "price: 1.5 1.4 2 2.1",
                            "stock: 40 40 25 25",
                        ),
                    "Total of all regions" to
                        listOf("region: null", "product: null", "units: 36", "price: 10.5"),
                    "Queries of another panel" to sorted,
                    UNSUPPORTED to listOf("name: here", "lat: 48", "lon: 9"),
                )

            assertEquals(expected, data.filterKeys(expected::containsKey).mapValues { (_, value) -> rowsOf(value) })
            assertEquals("revenue: 15 5.6 14 25.200000000000003 10.5", rowsOf(data.getValue("Revenue")).last())
            assertEquals(listOf("spatial"), data.getValue(UNSUPPORTED).unsupportedTransformations)
            val sales =
                data
                    .getValue("Limit from another query")
                    .frames
                    .single()
                    .fields
                    .last()
            assertEquals(48.0, sales.options.max)
        }

    @Test
    fun `the buckets of a histogram do not include the buckets below them`() =
        runTest {
            val states = shownStates()
            val buckets = dataOf(states.getValue("Buckets of a histogram")).frames.single()
            val names = buckets.fields.drop(1).map { nameOf(it, buckets) }

            assertTrue("$names", names.size > 2 && names.all { it.startsWith("up to ") && it.endsWith(" s") })
            assertEquals("up to +Inf s", names.last())
            val slowest = buckets.fields.last().column as Column.Numbers
            assertTrue("${slowest.values}", slowest.values.filterNotNull().all { it == 0.0 })
        }

    private suspend fun shownStates() =
        WiredApp().run { statesByTitle(profile, openWithToken(profile, "dragoneye-data")) }

    private fun dataOf(state: PanelState): PanelData {
        check(state is PanelState.Ready) { "The panel has the state $state" }
        assertEquals(emptyMap<String, String>(), state.data.errors)
        return state.data
    }

    private fun rowsOf(data: PanelData): List<String> {
        val frame = data.frames.single()
        return frame.fields.map { field ->
            val cells = List(field.column.size) { field.column.cellAt(it).plainText() }
            "${nameOf(field, frame)}: ${cells.joinToString(" ")}"
        }
    }

    private fun nameOf(
        field: Field,
        frame: Frame,
    ) = field.options.displayName ?: sourceName(field, frame, listOf(frame))

    private companion object {
        const val UNSUPPORTED = "A change that the app does not have"
    }
}
