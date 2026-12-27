package org.dr460nf1r3.dragoneye.push.unifiedpush

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.notify.PushDistributors
import org.dr460nf1r3.dragoneye.core.notify.PushEvents
import org.dr460nf1r3.dragoneye.core.notify.PushTransport
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface UnifiedPushModule {
    @Binds
    fun distributors(distributors: UnifiedPushDistributors): PushDistributors

    @Binds
    @IntoSet
    fun transport(transport: UnifiedPushTransport): PushTransport

    companion object {
        @Provides
        fun connector(
            @ApplicationContext context: Context,
        ): Connector = UnifiedPushConnector(context)

        @Provides
        @Singleton
        fun work(
            @ApplicationContext context: Context,
            events: PushEvents,
        ): EventWork = EventWork(context, events)
    }
}
