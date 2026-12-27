package org.dr460nf1r3.dragoneye.push.fcm

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.notify.PushTransport

@Module
@InstallIn(SingletonComponent::class)
internal interface FcmModule {
    @Binds
    @IntoSet
    fun transport(transport: FcmTransport): PushTransport

    @Binds
    fun firebase(firebase: GoogleFirebase): FirebaseSdk

    companion object {
        @Provides
        fun threads(): FcmThreads = FcmThreads()
    }
}
