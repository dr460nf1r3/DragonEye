package org.dr460nf1r3.dragoneye.core.assistant.engine

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.mapLatest
import org.dr460nf1r3.dragoneye.core.model.OwnProfile
import org.dr460nf1r3.dragoneye.core.model.ProfileId

/**
 * Runs the [work] only as long as the profile with the [id] has the same owner, and stops it otherwise. No request then
 * has the login of another user. Null if the owner is another one.
 */
@OptIn(ExperimentalCoroutinesApi::class)
internal suspend fun <T : Any> OwnProfile.whileOwned(
    id: ProfileId?,
    work: suspend () -> T,
): T? =
    profile
        .distinctUntilChangedBy { it?.id }
        .mapLatest { if (it == null || it.id != id) null else work() }
        .first()
