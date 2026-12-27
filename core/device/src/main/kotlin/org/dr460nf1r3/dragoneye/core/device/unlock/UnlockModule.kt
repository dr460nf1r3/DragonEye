package org.dr460nf1r3.dragoneye.core.device.unlock

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.model.DeviceUnlock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object UnlockModule {
    /** The app attaches its prompt to this. Until then each request is refused. */
    @Provides
    @Singleton
    fun promptedUnlock(): PromptedUnlock = PromptedUnlock()

    @Provides
    fun unlock(prompted: PromptedUnlock): DeviceUnlock = prompted
}
