package org.dr460nf1r3.dragoneye.core.notify

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FcmAppTest {
    private val app =
        FcmApp(
            projectId = "0-project",
            applicationId = "1:42:android:1f",
            apiKey = "A" + "x".repeat(38),
            senderId = "42",
        )

    @Test
    fun `only values that the Firebase SDK accepts are usable`() {
        assertTrue(app.isUsable)

        val broken =
            listOf(
                app.copy(projectId = ""),
                app.copy(senderId = " "),
                app.copy(applicationId = "1-42-android-1f"),
                app.copy(apiKey = "A" + "x".repeat(37)),
                app.copy(apiKey = "A\u0663" + "x".repeat(37)),
                app.copy(apiKey = "Aé" + "x".repeat(37)),
                app.copy(apiKey = "B" + "x".repeat(38)),
            )
        assertEquals(emptyList<FcmApp>(), broken.filter(FcmApp::isUsable))
    }
}
