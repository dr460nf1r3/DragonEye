package org.dr460nf1r3.dragoneye.wear.watch

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.Multibinds
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import org.dr460nf1r3.dragoneye.core.wear.ProofLink

@Module
@InstallIn(SingletonComponent::class)
internal interface WearWatchModule {
    @Binds
    fun phone(link: WatchPhoneLink): PhoneLink

    @Binds
    fun proof(link: WatchProofLink): ProofLink

    @Binds
    fun dataLayer(dataLayer: GoogleWatchDataLayer): WatchDataLayer

    @Multibinds
    fun observers(): Set<PhoneDataObserver>
}
