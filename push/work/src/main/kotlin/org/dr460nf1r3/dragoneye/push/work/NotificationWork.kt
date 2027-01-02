package org.dr460nf1r3.dragoneye.push.work

import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.notify.AlertNotifier
import org.dr460nf1r3.dragoneye.core.notify.InvestigationRun
import org.dr460nf1r3.dragoneye.core.notify.NotificationStore
import org.dr460nf1r3.dragoneye.core.notify.PushRegistrar
import org.dr460nf1r3.dragoneye.core.notify.RefreshQueue
import org.dr460nf1r3.dragoneye.core.notify.SilenceNotifier

/** What the workers need from the app. WorkManager creates them, so Hilt cannot give it to their constructors. */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface NotificationWork {
    fun profiles(): ProfileStore

    fun store(): NotificationStore

    fun notifier(): AlertNotifier

    fun silences(): SilenceNotifier

    fun queue(): RefreshQueue

    fun investigations(): InvestigationRun

    fun registrar(): PushRegistrar
}
