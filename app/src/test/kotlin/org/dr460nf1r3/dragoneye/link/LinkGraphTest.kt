package org.dr460nf1r3.dragoneye.link

import android.content.Intent
import android.content.pm.PackageManager.GET_META_DATA
import android.content.res.XmlResourceParser
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import org.dr460nf1r3.dragoneye.MainActivity
import org.dr460nf1r3.dragoneye.RealScreens
import org.dr460nf1r3.dragoneye.surface.surfaceDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

/** Runs with the real object graph and the shortcuts of the manifest. */
@RunWith(RobolectricTestRunner::class)
class LinkGraphTest {
    @get:Rule
    val compose = createAndroidComposeRule<MainActivity>()

    private val screens = RealScreens(compose)

    @Test
    fun `each static shortcut opens its screen`() {
        val shortcuts = staticShortcuts()
        assertEquals(2, shortcuts.size)
        shortcuts.forEach { shortcut ->
            assertEquals(MainActivity::class.java.name, shortcut.component?.className)
            assertNotNull("$shortcut opens nothing", shortcut.surfaceDestination())
        }
        screens.addProfile()

        send(shortcuts.first())
        screens.waitFor(hasText("Alerts") and isSelected(), "the shortcut does not open the alerts")

        send(shortcuts.last())
        screens.waitFor(hasText("New silence"), "the shortcut does not open the form")
    }

    private fun send(intent: Intent) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        instrumentation.runOnMainSync { instrumentation.callActivityOnNewIntent(compose.activity, intent) }
    }

    private fun staticShortcuts(): List<Intent> {
        val info = compose.activity.run { packageManager.getActivityInfo(componentName, GET_META_DATA) }
        val xml = checkNotNull(info.loadXmlMetaData(compose.activity.packageManager, "android.app.shortcuts"))
        return generateSequence { xml.next() }
            .takeWhile { it != XmlPullParser.END_DOCUMENT }
            .filter { it == XmlPullParser.START_TAG && xml.name == "intent" }
            .map { xml.intent() }
            .toList()
    }

    private fun XmlResourceParser.intent() =
        Intent(getAttributeValue(ANDROID, "action")).setClassName(
            getAttributeValue(ANDROID, "targetPackage"),
            getAttributeValue(ANDROID, "targetClass"),
        )
}
