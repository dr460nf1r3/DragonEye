package org.dr460nf1r3.dragoneye.backup

import android.app.Application
import android.content.Context
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.test.core.app.ApplicationProvider
import androidx.work.Configuration
import androidx.work.WorkManager
import org.dr460nf1r3.dragoneye.DragonEyeApplication
import org.dr460nf1r3.dragoneye.FakeKeystore
import org.dr460nf1r3.dragoneye.testing.screens.waitFor
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter
import java.io.File

/** The files are there before the process, so the test creates the application of the manifest by itself. */
@RunWith(RobolectricTestRunner::class)
@Config(application = Application::class)
class RepairAtStartTest {
    @get:Rule(order = 0)
    val keystore = FakeKeystore()

    @get:Rule(order = 1)
    val compose = createComposeRule()

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val settings = File(context.filesDir, "settings").apply { mkdirs() }

    @Test
    fun `the start of the app takes back a restore that did not end`() {
        val lock = File(settings, "app-lock.json").apply { writeText("""{"isEnabled":false}""") }
        val journal = File(settings, "restore-journal.json")
        journal.writeText("""{"mark":"m","old":[],"new":["half"],"settings":{"app-lock":{"isEnabled":true}}}""")

        if (!WorkManager.isInitialized()) WorkManager.initialize(context, Configuration.Builder().build())
        DragonEyeApplication().apply {
            ReflectionHelpers.callInstanceMethod<Unit>(
                this,
                "attachBaseContext",
                ClassParameter.from(Context::class.java, context),
            )
            onCreate()
        }

        compose.waitFor("the restore is not taken back") { !journal.exists() }
        assertEquals("""{"isEnabled":true}""", lock.readText())
    }
}
