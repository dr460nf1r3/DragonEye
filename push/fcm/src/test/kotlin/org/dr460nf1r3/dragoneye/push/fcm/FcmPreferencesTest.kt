package org.dr460nf1r3.dragoneye.push.fcm

import android.app.Application
import android.content.Context
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class FcmPreferencesTest {
    private val application: Application = RuntimeEnvironment.getApplication()
    private val registration = FcmRegistration(HOME_APP, setOf(ProfileId("home"), ProfileId("work")))

    @Test
    fun `an unreadable value does not end the process that a message started`() {
        val file = application.getSharedPreferences("fcm", Context.MODE_PRIVATE)
        file.edit().putString("registration", "{}").commit()

        assertEquals(null, FcmPreferences(application).registration)

        FcmPreferences(application).registration = registration
        assertEquals(registration, FcmPreferences(application).registration)
    }
}
