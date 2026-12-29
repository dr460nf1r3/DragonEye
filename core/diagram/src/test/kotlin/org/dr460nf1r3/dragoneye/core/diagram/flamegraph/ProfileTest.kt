package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

import org.dr460nf1r3.dragoneye.core.dashboard.model.Column
import org.dr460nf1r3.dragoneye.core.diagram.fieldOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Ported from packages/grafana-flamegraph/src/FlameGraph/dataTransform.test.ts of Grafana 13.4.0 (Apache-2.0). */
class ProfileTest {
    @Test
    fun `a call starts at the end of the one before it`() {
        val profile =
            read(
                profileFrame(
                    levels = listOf(0, 1, 2, 3, 2, 1, 2, 3, 4),
                    values = listOf(10, 5, 3, 1, 1, 4, 3, 2, 1),
                ),
            )

        assertEquals(listOf(0.0, 0.0, 0.0, 0.0, 3.0, 5.0, 5.0, 5.0, 5.0), profile.starts.toList())
        assertEquals(listOf(9, 5, 4, 4, 5, 9, 9, 9, 9), profile.ends.toList())
        assertEquals(10.0, profile.total, 0.0)
    }

    @Test
    fun `several calls of one level are next to each other`() {
        val profile = read(profileFrame(levels = listOf(0, 1, 1, 1), values = listOf(10, 5, 3, 1)))

        assertEquals(listOf(0.0, 0.0, 5.0, 8.0), profile.starts.toList())
    }

    @Test
    fun `a comparison has the width of both profiles`() {
        val profile =
            read(
                profileFrame(levels = listOf(0, 1, 1), values = listOf(10, 6, 4))
                    .with(laterValues = listOf(20, 5, 15), laterOwn = listOf(0, 5, 15)),
            )

        assertEquals(listOf(30.0, 11.0, 19.0), List(3, profile::widthOf))
        assertEquals(listOf(0.0, 0.0, 11.0), profile.starts.toList())
    }

    @Test
    fun `wrong levels and costs do not stop the drawing`() {
        val profile =
            read(profileFrame(levels = listOf(2, 9, 9, 0), values = listOf(10, Double.NaN, -4, 5)))

        assertEquals(listOf(0, 1, 2, 0), profile.levels.toList())
        assertEquals(listOf(10.0, 0.0, 0.0, 5.0), List(4, profile::widthOf))
        assertEquals(15.0, profile.total, 0.0)
    }

    @Test
    fun `a call is found again in new data`() {
        val names = listOf("total", "main", "work", "work", "idle")
        val before = read(profileFrame(levels = listOf(0, 1, 2, 3, 1), values = listOf(10, 7, 6, 2, 3), names = names))
        val others = names.sortedDescending()
        val after = read(profileFrame(levels = listOf(0, 1, 1, 2, 3), values = listOf(9, 1, 8, 7, 2), names = others))

        assertEquals(listOf("total", "main", "work"), before.pathOf(2))
        assertEquals(3, before.find(before.pathOf(3)))
        assertNull(after.find(before.pathOf(2)))
        assertNull(before.find(emptyList()))
    }

    @Test
    fun `a call with the same name below another one is not the one of the path`() {
        val names = listOf("total", "main", "idle", "work")
        val profile = read(profileFrame(levels = listOf(0, 1, 1, 2), values = listOf(9, 4, 5, 5), names = names))

        assertNull(profile.find(listOf("total", "main", "work")))
        assertEquals(3, profile.find(listOf("total", "idle", "work")))
    }

    @Test
    fun `names the field that a profile needs`() {
        val frame = profileFrame(levels = listOf(0), values = listOf(1))
        val withTexts = frame.fields.map { if (it.name == "self") fieldOf("self", Column.Texts(listOf("a"))) else it }

        assertEquals(ProfileResult.MissingField("level"), profileOf(frame.copy(fields = frame.fields.drop(1))))
        assertEquals(ProfileResult.NoNumbers("self"), profileOf(frame.copy(fields = withTexts)))
    }
}
