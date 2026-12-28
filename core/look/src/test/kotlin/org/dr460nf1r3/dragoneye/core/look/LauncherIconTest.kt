package org.dr460nf1r3.dragoneye.core.look

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

@RunWith(RobolectricTestRunner::class)
class LauncherIconTest {
    private val resources = RuntimeEnvironment.getApplication().resources

    /** A themed icon has one colour, so the coloured layer would lose the pupil and the iris. */
    @Test
    fun `the themed icon has a layer of its own`() {
        val layers = mutableMapOf<String, Int>()
        resources.getXml(R.mipmap.ic_launcher).use { icon ->
            while (icon.next() != XmlPullParser.END_DOCUMENT) {
                if (icon.eventType == XmlPullParser.START_TAG && icon.name != "adaptive-icon") {
                    layers[icon.name] = icon.getAttributeResourceValue(ANDROID, "drawable", 0)
                }
            }
        }

        assertEquals(
            mapOf(
                "background" to R.drawable.ic_launcher_background,
                "foreground" to R.drawable.ic_launcher_foreground,
                "monochrome" to R.drawable.ic_launcher_monochrome,
            ),
            layers,
        )
    }
}
