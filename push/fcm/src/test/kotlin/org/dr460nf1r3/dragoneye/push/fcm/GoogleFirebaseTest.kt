package org.dr460nf1r3.dragoneye.push.fcm

import android.app.Application
import android.content.Intent
import android.content.pm.PackageManager.GET_META_DATA
import android.content.pm.PackageManager.GET_PROVIDERS
import com.google.android.gms.tasks.Tasks
import com.google.firebase.FirebaseApp
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.IOException

/** Runs the real SDK, but no call that needs Google Play services or a network. */
@RunWith(RobolectricTestRunner::class)
class GoogleFirebaseTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val packages = application.packageManager
    private val firebase = GoogleFirebase(application)

    @After
    fun stopFirebase() {
        FirebaseApp.getApps(application).forEach(FirebaseApp::delete)
    }

    @Test
    fun `starts Firebase with the values of the relay`() {
        firebase.start(HOME_APP)

        val options = FirebaseApp.getInstance().options
        assertEquals(
            HOME_APP,
            HOME_APP.copy(
                projectId = options.projectId.orEmpty(),
                applicationId = options.applicationId,
                apiKey = options.apiKey,
                senderId = options.gcmSenderId.orEmpty(),
            ),
        )
    }

    @Test
    fun `keeps the running Firebase for the same values and replaces it for others`() {
        firebase.start(HOME_APP)
        val first = FirebaseApp.getInstance()

        firebase.start(HOME_APP.copy())
        assertSame(first, FirebaseApp.getInstance())

        firebase.start(OTHER_APP)
        assertEquals("0-other", FirebaseApp.getInstance().options.projectId)
    }

    @Test
    fun `does not register or export before the app asks for it`() {
        firebase.start(HOME_APP)

        assertFalse(FirebaseMessaging.getInstance().isAutoInitEnabled)
        assertFalse(FirebaseMessaging.getInstance().deliveryMetricsExportToBigQueryEnabled())
        val switches = packages.getApplicationInfo(application.packageName, GET_META_DATA).metaData
        assertTrue(switches.containsKey("delivery_metrics_exported_to_big_query_enabled"))
    }

    @Test
    fun `the SDK does not start with the process`() {
        val providers = packages.getPackageInfo(application.packageName, GET_PROVIDERS).providers.orEmpty()

        assertEquals(emptyList<String>(), providers.map { it.name }.filter { "firebase" in it })
        assertEquals(emptyList<FirebaseApp>(), FirebaseApp.getApps(application))
    }

    @Test
    fun `Firebase gives its events to our service`() {
        val intent = Intent("com.google.firebase.MESSAGING_EVENT").setPackage(application.packageName)

        assertEquals(FcmService::class.java.name, packages.resolveService(intent, 0)?.serviceInfo?.name)
    }

    @Test
    fun `the SDK permits the registration with an installation ID`() =
        runTest {
            firebase.start(HOME_APP)

            assertTrue(firebase.unregister())
        }

    @Test
    fun `a phone without Google Play services has no FCM`() {
        assertFalse(firebase.isSupported)
    }

    @Test
    fun `an error of Google is an answer and not an exception`() =
        runTest {
            assertTrue(Tasks.forResult(null).succeeds())
            assertFalse(Tasks.forException<Unit>(IOException("SERVICE_NOT_AVAILABLE")).succeeds())
        }
}
