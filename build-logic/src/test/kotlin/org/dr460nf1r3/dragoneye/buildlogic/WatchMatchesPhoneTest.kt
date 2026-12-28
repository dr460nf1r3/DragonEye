package org.dr460nf1r3.dragoneye.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val ID = "org.example.app"

class WatchMatchesPhoneTest {
    @get:Rule
    val directory: TemporaryFolder = TemporaryFolder()

    @Test
    fun `accepts two applications with the same ID and version`() {
        assertEquals(emptyList<String>(), differencesOf(phone = manifest(), watch = manifest()))
    }

    @Test
    fun `finds each difference`() {
        assertEquals(
            listOf(
                "the application ID is $ID.wear, not $ID",
                "the version code is 10, not 20",
                "the version name is 1.0, not 2.0",
            ),
            differencesOf(phone = manifest(), watch = manifest("$ID.wear", code = 10, name = "1.0")),
        )
    }

    private fun manifest(
        applicationId: String = ID,
        code: Int = 20,
        name: String = "2.0",
    ) = directory.newFile().apply {
        writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$applicationId"
                android:versionCode="$code" android:versionName="$name" />
            """.trimIndent(),
        )
    }
}
