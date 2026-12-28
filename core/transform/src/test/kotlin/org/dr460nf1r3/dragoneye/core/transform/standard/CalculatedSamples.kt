package org.dr460nf1r3.dragoneye.core.transform.standard

import org.dr460nf1r3.dragoneye.core.dashboard.model.Frame
import org.dr460nf1r3.dragoneye.core.transform.after
import org.dr460nf1r3.dragoneye.core.transform.flags
import org.dr460nf1r3.dragoneye.core.transform.frameOf
import org.dr460nf1r3.dragoneye.core.transform.numbers
import org.dr460nf1r3.dragoneye.core.transform.texts
import org.dr460nf1r3.dragoneye.core.transform.times

internal val SERIES_A: Frame = frameOf(times("TheTime", 1000, 2000), numbers("A", 1, 100))

internal val SERIES_BC: Frame =
    frameOf(
        times("TheTime", 1000, 2000),
        numbers("B", 2, 200),
        numbers("C", 3, 300),
        texts("D", "first", "second"),
        flags("E", listOf(true, false)),
        refId = "B",
    )

/** Runs `calculateField` with [options] in JSON. */
internal fun calculated(
    vararg frames: Frame,
    options: String,
): List<Frame> = frames.toList().after("calculateField", options = "{$options}")
