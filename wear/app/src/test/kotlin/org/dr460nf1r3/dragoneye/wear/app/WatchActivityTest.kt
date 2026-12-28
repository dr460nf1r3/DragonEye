package org.dr460nf1r3.dragoneye.wear.app

import android.content.pm.ApplicationInfo
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// The SDK of Google finds out on its own threads that there is no service.
private const val ANSWER_OF_THE_SDK = 10_000L

/** The real wiring of the watch, whose Google Play services are missing here. */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w227dp-h500dp-round-watch")
class WatchActivityTest {
    @get:Rule
    val compose = createAndroidComposeRule<WatchActivity>()

    @Test
    fun `a watch without Google Play services says that it finds no phone`() {
        compose.waitUntil(ANSWER_OF_THE_SDK) { compose.onAllNodes(hasText("No phone")).fetchSemanticsNodes().size == 1 }
    }

    @Test
    fun `the watch has the application ID of the phone and makes no backup`() {
        val info = compose.activity.applicationInfo

        assertEquals("org.dr460nf1r3.dragoneye", info.packageName)
        assertEquals(0, info.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }
}
