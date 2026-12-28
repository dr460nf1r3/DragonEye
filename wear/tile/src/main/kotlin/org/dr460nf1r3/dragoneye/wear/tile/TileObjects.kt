package org.dr460nf1r3.dragoneye.wear.tile

import android.content.Context
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import org.dr460nf1r3.dragoneye.core.wear.PhoneLink
import java.time.Clock

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface TileObjects {
    fun phone(): PhoneLink

    fun clock(): Clock
}

internal suspend fun Context.glance(): Glance {
    val objects = EntryPointAccessors.fromApplication(this, TileObjects::class.java)
    return objects.phone().glanceAt(objects.clock()::instant)
}
