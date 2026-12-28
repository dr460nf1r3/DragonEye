package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random
import kotlin.time.measureTime

/**
 * The first cases are ported from packages/grafana-flamegraph/src/FlameGraph/rendering.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class FlameLayoutTest {
    @Test
    fun `a bar has the share of its call`() {
        val profile = read(profileFrame(levels = listOf(0, 1, 1), values = listOf(100, 50, 50)))

        val rows = profile.bars(focus = null, width = 300f, least = 1f)

        assertEquals(
            listOf(
                listOf(FlameBar(call = 0, start = 0f, end = 300f)),
                listOf(FlameBar(call = 1, start = 0f, end = 150f), FlameBar(call = 2, start = 150f, end = 300f)),
            ),
            rows,
        )
    }

    @Test
    fun `narrow calls next to each other are one grey bar without the calls below them`() {
        val profile =
            read(
                profileFrame(
                    levels = listOf(0, 1, 1, 2, 1, 1),
                    values = listOf(100, 0.4, 0.4, 0.4, 50, 0.4),
                ),
            )

        val (_, row) = profile.bars(focus = null, width = 100f, least = 1f)

        assertEquals(listOf(null, 4, null), row.map { it.call })
        assertEquals(0f, row.first().start, 0f)
        assertEquals(0.8f, row.first().end, 0.001f)
        assertEquals(50.8f, row.last().start, 0.001f)
        assertEquals(2, profile.bars(focus = null, width = 100f, least = 1f).size)
    }

    @Test
    fun `a focus has the whole width, and so have the calls above it`() {
        val profile =
            drawnProfile(
                """
                [0/////////]
                [1//][2////]
                [3]  [4][5/]
                """.trimIndent(),
            )
        val focus = profile.names.indexOf("2")

        val rows = profile.bars(focus = focus, width = 70f, least = 1f)

        assertEquals(listOf(listOf("0"), listOf("2"), listOf("4", "5")), rows.names(profile))
        assertEquals(listOf(0f to 70f, 0f to 70f), rows.take(2).map { it.single().run { start to end } })
        assertEquals(listOf(0f, 30f), rows.last().map { it.start })
    }

    @Test
    fun `a touch finds the nearest call`() {
        val row =
            listOf(
                FlameBar(call = 4, start = 0f, end = 10f),
                FlameBar(call = null, start = 10f, end = 30f),
                FlameBar(call = 6, start = 30f, end = 50f),
            )

        assertEquals(listOf(4, 4, 6, 6, 6), listOf(3f, 19f, 21f, 40f, 90f).map(row::nearestCall))
        assertNull(row.drop(1).take(1).nearestCall(15f))
    }

    @Test
    fun `the largest profile is ready before a user sees a stop`() {
        val random = Random(seed = 7)
        var level = 0
        val levels =
            List(200_000) { row ->
                if (row == 0) 0 else random.nextInt(from = 1, until = (level + 2).coerceAtMost(60)).also { level = it }
            }
        val values = levels.map { 1_000.0 / (1 + it) }
        val profile = read(profileFrame(levels = levels, values = values))
        profile.bars(focus = null, width = 1_000f, least = 1f)

        val time = measureTime { profile.bars(focus = null, width = 1_000f, least = 1f) }

        assertTrue("$time", time.inWholeMilliseconds < 100)
    }

    private fun List<List<FlameBar>>.names(profile: Profile) =
        map { row -> row.map { profile.names[checkNotNull(it.call)] } }
}
