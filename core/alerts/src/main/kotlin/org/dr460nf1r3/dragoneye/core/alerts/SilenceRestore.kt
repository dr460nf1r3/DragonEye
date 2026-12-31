package org.dr460nf1r3.dragoneye.core.alerts

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * Makes the [silence] of before an action active again. Alertmanager does not start an ended one again, so that one
 * gets a copy. The user can repeat an undo that failed after this write, so a silence that already covers the same is
 * used again. The one of the action that the undo ends next is [replaced] and does not count.
 */
public suspend fun SilenceControl.restore(
    profile: Profile,
    silence: Silence,
    replaced: SilenceId? = null,
): Outcome<SilenceId> =
    silences(profile).then { all ->
        val existing = all.filter { it.state != SilenceState.EXPIRED }
        val earlier = existing.find { it.id != replaced && it.covers(silence) }
        when {
            earlier != null -> Outcome.Success(earlier.id)
            existing.any { it.id == silence.id } -> save(profile, silence.toDraft())
            else -> save(profile, silence.toCopy())
        }
    }

private fun Silence.covers(other: Silence): Boolean =
    startsLike(other) &&
        end == other.end &&
        matchers.toSet() == other.matchers.toSet() &&
        creator == other.creator &&
        comment == other.comment

// The server moves a start in the past to the time of the save, so the copy of a silence can start later than it.
private fun Silence.startsLike(other: Silence): Boolean =
    if (state == SilenceState.ACTIVE) {
        other.state != SilenceState.PENDING || start >= other.start
    } else {
        start == other.start
    }

private fun Silence.toCopy(): SilenceDraft =
    toDraft().copy(id = null, start = start.takeIf { state == SilenceState.PENDING })
