package org.dr460nf1r3.dragoneye.surface

import android.content.Intent
import org.dr460nf1r3.dragoneye.core.surface.SurfaceDestination

/** What the app gives to this module. A tap on a surface opens the app behind its lock. */
fun interface SurfaceLinks {
    /** Without a [destination] it opens the app as its icon does. */
    fun open(destination: SurfaceDestination?): Intent
}
