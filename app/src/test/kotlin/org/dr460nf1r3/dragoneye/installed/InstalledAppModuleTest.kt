package org.dr460nf1r3.dragoneye.installed

import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class InstalledAppModuleTest {
    private val application get() = RuntimeEnvironment.getApplication()
    private val installed by lazy { InstalledAppModule.installedApp(application) }

    /** A wrong flavor sends the user to an APK that Android installs as a second app. */
    @Test
    fun `an update has the file of the installed flavor`() {
        val flavor = if (application.packageName.endsWith(".foss")) "foss" else "full"

        val file = installed.fileOf(ReleaseVersion(major = 9, minor = 8, patch = 7))

        assertEquals("dragoneye-9.8.7-$flavor.apk", file)
    }

    @Test
    fun `the version is the one that Android shows`() {
        val shown = application.packageManager.getPackageInfo(application.packageName, 0).versionName

        assertEquals(shown, installed.version.toString())
    }

    @Test
    fun `the APK has the changes of its own version only`() {
        val versions = installed.changes.lines().filter { it.startsWith("## ") }

        assertEquals(emptyList<String>(), versions)
    }
}
