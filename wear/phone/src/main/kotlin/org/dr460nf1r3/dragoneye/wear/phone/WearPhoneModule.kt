package org.dr460nf1r3.dragoneye.wear.phone

import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import org.dr460nf1r3.dragoneye.core.alerts.AlertObserver
import org.dr460nf1r3.dragoneye.core.model.KeptContent
import org.dr460nf1r3.dragoneye.core.wear.ActionLog
import org.dr460nf1r3.dragoneye.core.wear.WatchDebts
import org.dr460nf1r3.dragoneye.core.wear.WatchItems
import org.dr460nf1r3.dragoneye.core.wear.WatchOutlet
import org.dr460nf1r3.dragoneye.core.wear.WatchPublisher
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface WearPhoneModule {
    @Binds
    fun dataLayer(dataLayer: GooglePhoneDataLayer): PhoneDataLayer

    @Binds
    fun outlet(outlet: DataLayerOutlet): WatchOutlet

    @Binds
    fun debts(debts: StoredWatchDebts): WatchDebts

    @Binds
    fun actionLog(log: StoredActionLog): ActionLog

    @Binds
    @IntoSet
    fun alertObserver(publisher: WatchPublisher): AlertObserver

    @Binds
    @IntoSet
    fun keptContent(items: WatchItems): KeptContent

    companion object {
        @Provides
        @Singleton
        fun scope(): WearScope = WearScope()
    }
}
