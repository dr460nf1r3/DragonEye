package org.dr460nf1r3.dragoneye.feature.silences.action

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object SilenceScopeModule {
    @Provides
    @Singleton
    fun scope(): SilenceScope = SilenceScope()
}
