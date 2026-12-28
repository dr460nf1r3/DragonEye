package org.dr460nf1r3.dragoneye.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

private const val FULL = "org.dr460nf1r3.dragoneye"
private const val FOSS = "org.dr460nf1r3.dragoneye.foss"

class FlavorsSideBySideTest {
    @get:Rule
    val directory: TemporaryFolder = TemporaryFolder()

    @Test
    fun `accepts two applications that only share the redirect of the login`() {
        assertEquals(emptyList<String>(), problemsOf(manifest(FULL), manifest(FOSS)))
    }

    @Test
    fun `finds an application ID that is not the one of its flavor`() {
        val problems = problemsOf(manifest(FULL), manifest(FULL, provider = "other"))

        assertEquals("the application IDs are [$FULL, $FULL], not [$FULL, $FOSS]", problems.first())
    }

    @Test
    fun `finds what Android permits only once on a phone`() {
        val first = """<provider android:authorities="one;shared" />"""
        val second = """<provider android:authorities="two;shared" />"""
        assertEquals(
            listOf("both flavors have the provider shared"),
            problemsOf(manifest(FULL, inApplication = first), manifest(FOSS, inApplication = second)),
        )
        val permission = """<permission android:name="shared" />"""
        assertEquals(
            listOf("both flavors have the permission shared"),
            problemsOf(manifest(FULL, inManifest = permission), manifest(FOSS, inManifest = permission)),
        )
    }

    @Test
    fun `finds a second address that both applications open`() {
        val link = """<activity><intent-filter><data android:scheme="dragoneye" /></intent-filter></activity>"""

        assertEquals(
            listOf("both flavors have the data dragoneye"),
            problemsOf(manifest(FULL, inApplication = link), manifest(FOSS, inApplication = link)),
        )
    }

    @Test
    fun `finds the permission to install an application`() {
        val permission = """<uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />"""

        assertEquals(
            listOf("$FOSS can install applications"),
            problemsOf(manifest(FULL), manifest(FOSS, inManifest = permission)),
        )
    }

    private fun manifest(
        applicationId: String,
        provider: String = applicationId,
        inApplication: String = "",
        inManifest: String = "",
    ) = directory.newFile().apply {
        writeText(
            """
            <manifest xmlns:android="http://schemas.android.com/apk/res/android" package="$applicationId">
                $inManifest
                <application>
                    <provider android:authorities="$provider.startup" />
                    <activity><intent-filter><data android:scheme="$FULL" /></intent-filter></activity>
                    $inApplication
                </application>
            </manifest>
            """.trimIndent(),
        )
    }
}
