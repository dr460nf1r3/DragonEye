package org.dr460nf1r3.dragoneye.testing.fakes

import java.io.IOException

open class FakeFile internal constructor() {
    /** The file does not work while it is true. */
    var isBroken = false

    internal fun open() {
        if (isBroken) throw IOException("The disk is full")
    }
}
