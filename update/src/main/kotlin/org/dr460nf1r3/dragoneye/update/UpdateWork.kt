package org.dr460nf1r3.dragoneye.update

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.update.UpdateCheck

/** What the worker needs from the app. WorkManager creates it, so Hilt cannot give it to its constructor. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface UpdateWork {
    fun check(): UpdateCheck
}
