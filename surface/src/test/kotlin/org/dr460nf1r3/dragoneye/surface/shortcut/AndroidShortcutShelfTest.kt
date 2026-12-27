package org.dr460nf1r3.dragoneye.surface.shortcut

import android.content.pm.ShortcutManager
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.surface.DashboardShortcut
import org.dr460nf1r3.dragoneye.core.surface.PublishedShortcuts
import org.dr460nf1r3.dragoneye.core.surface.ShortcutPlan
import org.dr460nf1r3.dragoneye.surface.HOME
import org.dr460nf1r3.dragoneye.surface.OFFICE
import org.dr460nf1r3.dragoneye.surface.SurfaceApplication
import org.dr460nf1r3.dragoneye.surface.application
import org.dr460nf1r3.dragoneye.surface.destination
import org.dr460nf1r3.dragoneye.surface.installLauncherActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(application = SurfaceApplication::class)
class AndroidShortcutShelfTest {
    private val shelf by lazy { AndroidShortcutShelf(application, application.graph.surfaceLinks()) }
    private val manager get() = application.getSystemService(ShortcutManager::class.java)
    private val nodes = DashboardShortcut(HOME.id, uid = "nodes", title = "Nodes")
    private val mail = DashboardShortcut(OFFICE.id, uid = "mail", title = "Mail")

    @Before
    fun install() {
        installLauncherActivity()
    }

    @Test
    fun `publishes the dashboards and removes the ones that are not in the plan`() =
        runTest {
            shelf.apply(planOf(nodes, mail))
            assertEquals(setOf(nodes, mail), shelf.published().dynamic.toSet())

            shelf.apply(planOf(mail))

            assertEquals(PublishedShortcuts(dynamic = listOf(mail)), shelf.published())
            assertEquals(
                mail.destination.toString(),
                manager.dynamicShortcuts
                    .single()
                    .intent
                    .destination,
            )
        }

    @Test
    fun `a pinned shortcut gets the neutral name`() =
        runTest {
            pin(nodes)

            shelf.apply(planOf().copy(pinned = listOf(nodes.copy(title = null))))

            assertEquals("Dashboard", manager.pinnedShortcuts.single().shortLabel)
        }

    @Test
    fun `a pinned shortcut of a deleted profile does not work any more`() =
        runTest {
            pin(mail)

            shelf.apply(planOf().copy(disabled = listOf(mail)))

            assertThrows(IllegalArgumentException::class.java) { pinByHand(mail) }
        }

    // The launcher does this when the user drags a shortcut to the home screen.
    private suspend fun pin(shortcut: DashboardShortcut) {
        pinByHand(shortcut)
        assertEquals(listOf(shortcut), shelf.published().pinned)
    }

    // Android refuses a shortcut that is disabled.
    private fun pinByHand(shortcut: DashboardShortcut) {
        val info =
            ShortcutInfoCompat
                .Builder(application, shortcut.id)
                .setShortLabel(checkNotNull(shortcut.title))
                .setIntent(application.graph.surfaceLinks().open(shortcut.destination))
                .build()
        ShortcutManagerCompat.requestPinShortcut(application, info, null)
    }

    private fun planOf(vararg dynamic: DashboardShortcut) =
        ShortcutPlan(dynamic = dynamic.toList(), pinned = emptyList(), disabled = emptyList())
}
