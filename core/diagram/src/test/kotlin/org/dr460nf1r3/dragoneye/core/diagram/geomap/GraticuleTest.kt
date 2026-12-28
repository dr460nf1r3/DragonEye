package org.dr460nf1r3.dragoneye.core.diagram.geomap

import android.content.res.Resources
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.util.Locale

@RunWith(RobolectricTestRunner::class)
class GraticuleTest {
    private val words: Resources get() = RuntimeEnvironment.getApplication().resources

    @Test
    fun `the lines are at least one finger apart`() {
        assertEquals(listOf(90.0, 45.0, 2.0, 0.1), listOf(1f, 2f, 80f, 1_000f).map { graticuleStep(it, least = 64f) })
    }

    @Test
    fun `a line is inside of the visible part`() {
        assertEquals(listOf(-30.0, 0.0, 30.0), linesIn(-40.0..45.0, step = 30.0))
        assertEquals(listOf(0.1, 0.2, 0.3), linesIn(0.1..0.35, step = 0.1))
    }

    @Test
    fun `a line has the name of its half of the earth`() {
        val texts = Coordinates(words, Locale.US)

        assertEquals(listOf("90° W", "0°", "12.5° E"), listOf(-90.0, 0.0, 12.5).map(texts::longitude))
        assertEquals(listOf("45° S", "0°", "60° N"), listOf(-45.0, 0.0, 60.0).map(texts::latitude))
    }

    @Test
    @Config(qualifiers = "de")
    fun `the names are in the language of the user`() {
        assertEquals("12,5° O", Coordinates(words, Locale.GERMANY).longitude(12.5))
    }

    private fun linesIn(
        visible: ClosedFloatingPointRange<Double>,
        step: Double,
    ) = buildList { forEachDegree(visible, step, ::add) }
}
