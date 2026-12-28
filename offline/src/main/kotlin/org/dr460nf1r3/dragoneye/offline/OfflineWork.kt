package org.dr460nf1r3.dragoneye.offline

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/** What the worker needs from the app. WorkManager creates it, so Hilt cannot give it to its constructor. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface OfflineWork {
    fun offlineRefresh(): OfflineRefresh
}
