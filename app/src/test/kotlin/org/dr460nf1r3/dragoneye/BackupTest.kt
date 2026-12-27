package org.dr460nf1r3.dragoneye

import android.content.pm.ApplicationInfo
import android.content.res.XmlResourceParser
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.xmlpull.v1.XmlPullParser

private const val ANDROID = "http://schemas.android.com/apk/res/android"

private val PLACES_OF_FILES =
    setOf("root", "file", "database", "sharedpref", "external").flatMapTo(mutableSetOf()) { place ->
        if (place == "external") listOf(place) else listOf(place, "device_$place")
    }

/** The app stores credentials, and the key that opens them never leaves the phone. */
@RunWith(RobolectricTestRunner::class)
class BackupTest {
    private val application = RuntimeEnvironment.getApplication()

    @Test
    fun `Android makes no backup of the app`() {
        assertEquals(0, application.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP)
    }

    @Test
    fun `neither the cloud nor a new phone gets a file`() {
        val excluded = mutableMapOf<String, Set<String>>()
        var section = ""
        application.resources.getXml(extractionRules()).use { rules ->
            rules.eachTag {
                if (rules.name == "exclude") {
                    assertEquals(".", rules.getAttributeValue(null, "path"))
                    excluded[section] = excluded.getValue(section) + rules.getAttributeValue(null, "domain")
                } else {
                    section = rules.name
                    excluded[section] = emptySet()
                }
            }
        }

        assertEquals(PLACES_OF_FILES, excluded["cloud-backup"])
        assertEquals(PLACES_OF_FILES, excluded["device-transfer"])
        assertEquals(setOf("data-extraction-rules", "cloud-backup", "device-transfer"), excluded.keys)
    }

    private fun extractionRules(): Int {
        var id = 0
        application.assets.openXmlResourceParser("AndroidManifest.xml").use { manifest ->
            manifest.eachTag {
                if (manifest.name == "application") {
                    id = manifest.getAttributeResourceValue(ANDROID, "dataExtractionRules", 0)
                }
            }
        }
        return id
    }

    private fun XmlResourceParser.eachTag(read: () -> Unit) {
        while (next() != XmlPullParser.END_DOCUMENT) {
            if (eventType == XmlPullParser.START_TAG) read()
        }
    }
}
