package org.dr460nf1r3.dragoneye.core.diagram.nodegraph

import androidx.compose.ui.geometry.Offset
import org.dr460nf1r3.dragoneye.core.diagram.ThreadCost
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.random.Random
import kotlin.time.Duration.Companion.seconds

private val GAPS = NodeGaps(along = 200f, across = 100f)
private const val MOST_NODES = 200
private const val MANY_EDGES = 2_000

class GraphLayoutTest {
    @Test
    fun `a grid is as in Grafana`() {
        val places = gridLayout(count = 5, width = 400f).places

        assertEquals(
            listOf(
                Offset(-60f, -60f),
                Offset(x = 60f, y = -60f),
                Offset(x = -60f, y = 80f),
                Offset(x = 60f, y = 80f),
                Offset(x = -60f, y = 220f),
            ),
            places,
        )
        assertEquals(
            "A narrow panel has one column",
            1,
            gridLayout(count = 3, width = 90f).places.distinctBy { it.x }.size,
        )
    }

    @Test
    fun `a chain is one line in the direction of its edges`() {
        val links = listOf(Link(source = 0, target = 1), Link(source = 1, target = 2))

        assertEquals(listOf(0f, 200f, 400f), layout(3, links).places.map { it.y })
        assertEquals(1, layout(3, links).places.distinctBy { it.x }.size)
        assertEquals(listOf(0f, 200f, 400f), layout(3, links, isDownward = false).places.map { it.x })
    }

    @Test
    fun `a node is below all nodes that lead to it`() {
        val links =
            listOf(
                Link(source = 0, target = 1),
                Link(source = 1, target = 2),
                Link(source = 0, target = 2),
                Link(source = 2, target = 3),
                Link(source = 0, target = 3),
            )

        assertEquals(listOf(0f, 200f, 400f, 600f), layout(4, links).places.map { it.y })
    }

    @Test
    fun `an edge that jumps over a layer goes around the node in it`() {
        val (places, bends) =
            layout(
                3,
                listOf(Link(source = 0, target = 1), Link(source = 1, target = 2), Link(source = 0, target = 2)),
            )

        val bend = bends.getValue(2).single()
        assertEquals(places[1].y, bend.y)
        assertTrue("$bend ${places[1]}", abs(bend.x - places[1].x) >= GAPS.across / 2)
    }

    @Test
    fun `the parent is over the middle of its children`() {
        val places =
            layout(4, listOf(Link(source = 0, target = 1), Link(source = 0, target = 2), Link(source = 0, target = 3)))
                .places

        assertEquals(places[2].x, places[0].x)
        assertEquals(listOf(100f, 100f), listOf(places[2].x - places[1].x, places[3].x - places[2].x))
    }

    @Test
    fun `neighbours are next to each other so that edges do not cross`() {
        val places =
            layout(6, listOf(Link(source = 0, target = 5), Link(source = 1, target = 4), Link(source = 2, target = 3)))
                .places

        assertEquals(places.take(3).map { it.x }, listOf(places[5].x, places[4].x, places[3].x))
    }

    @Test
    fun `a circle and a node with an edge to itself have a layout`() {
        val places =
            layout(
                3,
                listOf(
                    Link(source = 0, target = 1),
                    Link(source = 1, target = 2),
                    Link(source = 2, target = 0),
                    Link(1, 1),
                ),
            ).places

        assertEquals(listOf(0f, 200f, 400f), places.map { it.y })
    }

    @Test
    fun `a layer with many nodes has several rows`() {
        val places = layout(41, List(40) { Link(source = 0, target = it + 1) }).places

        val width = places.maxOf { it.x } - places.minOf { it.x }
        assertTrue("$width", width <= 1_000f)
        assertNoOverlap(places)
    }

    @Test
    fun `nodes without an edge are a block and not a line`() {
        val places = layout(30, emptyList()).places

        assertTrue(places.distinctBy { it.y }.size > 2)
        assertNoOverlap(places)
    }

    /** The largest graph that the app draws. The limit is far above the usual time, so a slow machine passes too. */
    @Test
    fun `the largest graph is ready before a user waits`() {
        val random = Random(seed = 1)
        val links = List(MANY_EDGES) { Link(random.nextInt(MOST_NODES), random.nextInt(MOST_NODES)) }
        var places = emptyList<Offset>()

        val time = ThreadCost.timeOf { places = layout(MOST_NODES, links).places }

        assertNoOverlap(places)
        assertTrue("$time", time < 2.seconds)
    }

    private fun layout(
        count: Int,
        links: List<Link>,
        isDownward: Boolean = true,
    ) = layeredLayout(count = count, links = links, gaps = GAPS, isDownward = isDownward)

    private fun assertNoOverlap(places: List<Offset>) {
        val nearest =
            places.withIndex().minOf { (index, place) ->
                places.drop(index + 1).minOfOrNull { (it - place).getDistance() } ?: Float.MAX_VALUE
            }
        assertTrue("$nearest", nearest >= GAPS.across - 1)
    }
}
