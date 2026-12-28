package org.dr460nf1r3.dragoneye.wear.app

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

private const val TILE = "androidx.wear.tiles.action.BIND_TILE_PROVIDER"
private const val COMPLICATION = "android.support.wearable.complications.ACTION_COMPLICATION_UPDATE_REQUEST"

/** The tile and the complication in the real app. */
@RunWith(RobolectricTestRunner::class)
class WatchSurfacesTest {
    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `only the system can ask for the tile and the complication`() {
        val permissions = listOf(TILE, COMPLICATION).map { serviceFor(it).permission.substringAfterLast('.') }

        assertEquals(listOf("BIND_TILE_PROVIDER", "BIND_COMPLICATION_PROVIDER"), permissions)
    }

    private fun serviceFor(action: String): ServiceInfo =
        app.packageManager
            .queryIntentServices(Intent(action).setPackage(app.packageName), PackageManager.MATCH_ALL)
            .single()
            .serviceInfo
}
