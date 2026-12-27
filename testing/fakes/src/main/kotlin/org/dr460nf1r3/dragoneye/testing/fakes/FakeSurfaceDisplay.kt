package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.surface.SurfaceDisplay

class FakeSurfaceDisplay : SurfaceDisplay {
    var redraws = 0
        private set

    override suspend fun redraw() {
        redraws++
    }
}
