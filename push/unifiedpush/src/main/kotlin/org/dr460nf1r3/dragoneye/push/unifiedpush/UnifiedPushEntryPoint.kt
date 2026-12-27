package org.dr460nf1r3.dragoneye.push.unifiedpush

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.model.Logger

/** What the [UnifiedPushService] needs, because Android creates it. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface UnifiedPushEntryPoint {
    fun work(): EventWork

    fun logger(): Logger
}
