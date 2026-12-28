package org.dr460nf1r3.dragoneye

import android.app.Application
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class LanguagesTest {
    private val resources = RuntimeEnvironment.getApplication().resources

    /** Robolectric does not read the manifest attribute, so the test reads the file that Gradle generates for it. */
    @Test
    fun `the language screen of Android offers each language of the app`() {
        val languages =
            resources.getXml(R.xml._generated_res_locale_config).use { file ->
                generateSequence { file.next().takeIf { it != XmlPullParser.END_DOCUMENT } }
                    .filter { it == XmlPullParser.START_TAG && file.name == "locale" }
                    .map { file.getAttributeValue(ANDROID, "name") }
                    .toList()
            }

        assertEquals(listOf("en", "de"), languages)
    }
}
