package org.dr460nf1r3.dragoneye.feature.assistant

import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** Deletes the chats that the phone keeps for a profile. */
fun interface ChatDeletion {
    suspend fun deleteAll(profile: ProfileId): Outcome<Unit>
}
