package org.dr460nf1r3.dragoneye.core.update

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.model.Outcome

public interface UpdateSettings {
    public val state: Flow<UpdateState>

    /** Two changes at the same time are both kept. The state stays as it is if the device cannot write it. */
    public suspend fun update(change: (UpdateState) -> UpdateState): Outcome<Unit>
}
