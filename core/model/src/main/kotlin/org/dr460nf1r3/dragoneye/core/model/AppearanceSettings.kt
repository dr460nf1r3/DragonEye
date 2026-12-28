package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.flow.Flow

/** Each change is one choice, so it cannot take back another one that the caller does not know yet. */
public interface AppearanceSettings {
    public val appearance: Flow<Appearance>

    /** The screens that are open change at once. */
    public suspend fun setMode(mode: ThemeMode): Outcome<Unit>

    /** The screens that are open change at once. */
    public suspend fun setColors(colors: ThemeColors): Outcome<Unit>
}
