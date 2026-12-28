package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * Ported from packages/grafana-flamegraph/src/TopTable/FlameGraphTopTableContainer.test.tsx of Grafana 13.4.0
 * (Apache-2.0).
 */
class FunctionCostsTest {
    @Test
    fun `adds the costs of equal names`() {
        val profile =
            drawnProfile(
                """
                [0///////]
                [1][2/][3]
                """.trimIndent(),
            )

        assertEquals(
            listOf(
                FunctionCost(name = "0", own = 0.0, total = 10.0),
                FunctionCost(name = "1", own = 3.0, total = 3.0),
                FunctionCost(name = "2", own = 4.0, total = 4.0),
                FunctionCost(name = "3", own = 3.0, total = 3.0),
            ),
            profile.functions(),
        )
    }

    @Test
    fun `a call that calls itself does not count twice`() {
        val profile =
            read(
                profileFrame(
                    levels = listOf(0, 1, 2, 3, 1),
                    values = listOf(10, 6, 5, 4, 4),
                    own = listOf(0, 1, 1, 4, 4),
                    names = listOf("0", "1", "1", "2", "1"),
                ),
            )

        val function = profile.functions().single { it.name == "1" }

        assertEquals(FunctionCost(name = "1", own = 6.0, total = 10.0), function)
    }

    @Test
    fun `has the costs of both profiles`() {
        val profile =
            read(
                halfProfile().with(laterValues = listOf(100, 40), laterOwn = listOf(60, 40)),
            )

        assertEquals(FunctionCost(name = "f", own = 50.0, total = 50.0, later = 40.0), profile.functions().last())
    }

    @Test
    fun `sorts the functions and finds a part of their names`() {
        val functions =
            listOf(
                FunctionCost(name = "http.Serve", own = 1.0, total = 9.0),
                FunctionCost(name = "json.Encode", own = 5.0, total = 6.0),
                FunctionCost(name = "HTTP.close", own = 3.0, total = 3.0),
            )

        fun shown(
            order: FunctionOrder,
            search: String = "",
        ) = functions.shown(order, search) { -it.total }.map { functions.indexOf(it) }

        assertEquals(listOf(1, 2, 0), shown(FunctionOrder.OWN))
        assertEquals(listOf(0, 1, 2), shown(FunctionOrder.TOTAL))
        assertEquals(listOf(2, 0, 1), shown(FunctionOrder.NAME))
        assertEquals(listOf(2, 1, 0), shown(FunctionOrder.CHANGE))
        assertEquals(listOf(2, 0), shown(FunctionOrder.OWN, search = " http "))
    }
}
