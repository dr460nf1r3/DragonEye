package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then
import java.time.Instant

/**
 * Takes a change back. The change [saved] a silence, and [before] is the one that it changed or ended. Each of the two
 * can be null. It restores the earlier silence before it ends the new one, so a failure leaves no alert without a
 * silence. It covers what it covered before the change, so nobody counts the alerts or asks for a confirmation.
 */
public suspend fun SilenceControl.takeBack(
    profile: Profile,
    saved: SilenceId?,
    before: Silence?,
    now: Instant,
): Outcome<Unit> {
    val earlier = before?.takeIf { it.state != SilenceState.EXPIRED && it.end > now }
    val added = saved.takeUnless { it == earlier?.id }
    val restored: Outcome<Any> = earlier?.let { restore(profile, it, added) } ?: Outcome.Success(Unit)
    return restored.then { if (added == null) Outcome.Success(Unit) else expire(profile, added) }
}
