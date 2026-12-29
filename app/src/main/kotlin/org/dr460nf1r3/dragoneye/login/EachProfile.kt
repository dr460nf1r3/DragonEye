package org.dr460nf1r3.dragoneye.login

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore

/** The events of all profiles. It starts again when the user adds or removes one. */
@OptIn(ExperimentalCoroutinesApi::class)
internal fun <T> ProfileStore.mergeEach(events: (ProfileId) -> Flow<T>): Flow<T> =
    profiles
        .map { all -> all.map { it.id } }
        .distinctUntilChanged()
        .flatMapLatest { all -> all.map(events).merge() }
