package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

public interface AppearanceSettings {
    public val appearance: Flow<Appearance>

    /** The screens that are open change at once. */
    public suspend fun update(change: (Appearance) -> Appearance): Outcome<Unit>
}
