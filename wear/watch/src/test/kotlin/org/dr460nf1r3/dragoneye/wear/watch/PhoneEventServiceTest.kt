package org.dr460nf1r3.dragoneye.wear.watch

import android.content.Intent
import androidx.core.net.toUri
import org.dr460nf1r3.dragoneye.core.wear.WATCH_CAPABILITY
import org.dr460nf1r3.dragoneye.core.wear.WatchPaths
import org.dr460nf1r3.dragoneye.testing.fakes.SAMPLE_PROFILE
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

private const val ACTIONS = "com.google.android.gms.wearable"

/** Google Play services reads the manifest and the resources without the app. */
@RunWith(RobolectricTestRunner::class)
class PhoneEventServiceTest {
    private val application = RuntimeEnvironment.getApplication()

    @Test
    fun `new alerts and a removed phone app start the service`() {
        val service = listOf(PhoneEventService::class.java.name)
        val alerts = WatchPaths.itemOf(SAMPLE_PROFILE.id)

        assertEquals(service, startedBy("DATA_CHANGED", path = alerts))
        assertEquals(service, startedBy("CAPABILITY_CHANGED", path = "/dragoneye_phone"))
        assertEquals("the item of another app version", emptyList<String>(), startedBy("DATA_CHANGED", path = "/other"))
    }

    @Test
    fun `the phone finds the watch by its capability`() {
        val capabilities = application.resources.getStringArray(R.array.android_wear_capabilities)

        assertEquals(listOf(WATCH_CAPABILITY), capabilities.toList())
    }

    private fun startedBy(
        event: String,
        path: String,
    ): List<String> {
        val intent = Intent("$ACTIONS.$event", "wear://node$path".toUri()).setPackage(application.packageName)
        return application.packageManager.queryIntentServices(intent, 0).map { it.serviceInfo.name }
    }
}
