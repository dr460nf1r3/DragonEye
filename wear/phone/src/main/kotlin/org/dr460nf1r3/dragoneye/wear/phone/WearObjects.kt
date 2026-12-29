package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.wear.WatchRequests

/** Android creates a service and an initializer, and a test of them needs no Hilt component. */
@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface WearObjects {
    fun requests(): WatchRequests

    fun presence(): WatchPresence

    fun dataLayer(): PhoneDataLayer

    fun scope(): WearScope
}

internal fun wearObjects(context: Context): WearObjects =
    EntryPointAccessors.fromApplication(context, WearObjects::class.java)
