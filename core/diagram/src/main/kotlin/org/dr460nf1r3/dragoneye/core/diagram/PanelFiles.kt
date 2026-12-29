package org.dr460nf1r3.dragoneye.core.diagram

import androidx.compose.runtime.Stable
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** The files that the Grafana of the open dashboard serves, for example icons. See `GrafanaFiles`. */
@Stable
public fun interface PanelFiles {
    public suspend fun text(path: String): Outcome<String>

    /** The bytes of an image. */
    public suspend fun image(path: String): Outcome<ByteArray> = Outcome.Failure(StackError.NotFound)

    public companion object {
        /** A diagram without files draws what it can. */
        public val None: PanelFiles = PanelFiles { Outcome.Failure(StackError.NotFound) }
    }
}
