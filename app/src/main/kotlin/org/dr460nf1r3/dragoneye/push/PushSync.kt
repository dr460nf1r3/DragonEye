package org.dr460nf1r3.dragoneye.push

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.consumeEach
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.auth.SessionState
import org.dr460nf1r3.dragoneye.core.auth.Sessions
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.feature.notifications.PushSettingsListener
import javax.inject.Inject
import javax.inject.Singleton

/** Registers the phone again after each change that matters. Many changes during a registration cause only one more. */
@Singleton
internal class PushSync
    @Inject
    constructor(
        private val registrar: PushRegistrar,
        private val profiles: ProfileStore,
        private val sessions: Sessions,
        @param:AppScope private val scope: CoroutineScope,
    ) : PushSettingsListener {
        private val requests = Channel<Unit>(Channel.CONFLATED)

        /** Call it one time at the start of the process, which is also the first registration. */
        fun start() {
            scope.launch { requests.consumeEach { registrar.sync() } }
            scope.launch { merge(profileChanges(), logins()).collect { onChanged() } }
        }

        override fun onChanged() {
            requests.trySend(Unit)
        }

        private fun profileChanges(): Flow<Unit> = profiles.profiles.distinctUntilChanged().map {}

        @OptIn(ExperimentalCoroutinesApi::class)
        private fun logins(): Flow<Unit> =
            profiles.profiles
                .map { all -> all.map { it.id } }
                .distinctUntilChanged()
                .flatMapLatest { all -> all.map(::loginsOf).merge() }

        private fun loginsOf(profile: ProfileId): Flow<Unit> =
            sessions
                .state(profile)
                .map { it is SessionState.SignedIn }
                .distinctUntilChanged()
                .drop(1)
                .filter { it }
                .map {}
    }
