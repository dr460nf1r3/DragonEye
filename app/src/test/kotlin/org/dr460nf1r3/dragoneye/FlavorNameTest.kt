package org.dr460nf1r3.dragoneye

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

/** Both flavors can be on one phone, and only the name below the icon tells them apart. */
@RunWith(RobolectricTestRunner::class)
class FlavorNameTest {
    @Test
    fun `the launcher shows which flavor an app is`() {
        val application = RuntimeEnvironment.getApplication()
        val names =
            mapOf("org.dr460nf1r3.dragoneye" to "DragonEye", "org.dr460nf1r3.dragoneye.foss" to "DragonEye FOSS")

        val label = application.applicationInfo.loadLabel(application.packageManager).toString()

        assertEquals(names[application.packageName], label)
    }
}
