package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.dr460nf1r3.dragoneye.core.update.UpdateDisplay

/** Keeps the notifications about new versions in memory. */
class FakeUpdateDisplay : UpdateDisplay {
    /** Each notification that the user got, also the ones that are gone. */
    val announced = mutableListOf<ReleaseVersion>()
    var isOpen = false
        private set
    var shown: ReleaseVersion? = null
        private set

    override fun open() {
        isOpen = true
    }

    override fun announce(version: ReleaseVersion) {
        announced += version
        shown = version
    }

    override fun withdraw() {
        shown = null
    }

    override fun close() {
        withdraw()
        isOpen = false
    }
}
