package org.dr460nf1r3.dragoneye.core.health

import org.dr460nf1r3.dragoneye.core.model.Profile

/** The only entry point for a screen. The call never fails, because each part has its own error. */
public interface StackHealthSource {
    public suspend fun read(profile: Profile): StackHealth
}
