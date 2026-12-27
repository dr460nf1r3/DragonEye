package org.dr460nf1r3.dragoneye.wear.phone

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface WearPhoneModule {
    @Binds
    fun dataLayer(dataLayer: GooglePhoneDataLayer): PhoneDataLayer

    companion object {
        @Provides
        @Singleton
        fun scope(): WearScope = WearScope()
    }
}
