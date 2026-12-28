package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.times
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The type of a frame decides whether the app draws it.
 * Ported from packages/grafana-data/src/transformations/transformers/convertFrameType.test.ts of Grafana 13.4.0
 * (Apache-2.0).
 */
class ConvertFrameTypeTest {
    private val frames = listOf(frameOf(times("Time", 1000), numbers("Value", 1)))

    @Test
    fun `an exemplar is not a series any more`() {
        assertEquals(emptyList<Frame>(), frames.after("convertFrameType", options = """{"targetType": "exemplar"}"""))
    }

    @Test
    fun `another type changes nothing`() {
        assertEquals(frames, frames.after("convertFrameType", options = """{"targetType": "annotation"}"""))
        assertEquals(frames, frames.after("convertFrameType"))
        assertEquals(frames, frames.after("append"))
    }
}
