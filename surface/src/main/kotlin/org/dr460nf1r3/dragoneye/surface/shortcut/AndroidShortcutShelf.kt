package org.dr460nf1r3.dragoneye.surface.shortcut

import android.content.Context
import androidx.core.content.pm.ShortcutInfoCompat
import androidx.core.content.pm.ShortcutManagerCompat
import androidx.core.graphics.drawable.IconCompat
import dagger.hilt.android.qualifiers.ApplicationContext
import org.dr460nf1r3.dragoneye.core.surface.DashboardShortcut
import org.dr460nf1r3.dragoneye.core.surface.PublishedShortcuts
import org.dr460nf1r3.dragoneye.core.surface.ShortcutPlan
import org.dr460nf1r3.dragoneye.core.surface.ShortcutShelf
import org.dr460nf1r3.dragoneye.surface.R
import org.dr460nf1r3.dragoneye.surface.SurfaceIntents
import javax.inject.Inject

/** The shortcuts of the launcher. Android limits the calls from the background, and then a later plan corrects them. */
internal class AndroidShortcutShelf
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val intents: SurfaceIntents,
    ) : ShortcutShelf {
        override suspend fun published(): PublishedShortcuts =
            PublishedShortcuts(
                dynamic = dashboards(ShortcutManagerCompat.FLAG_MATCH_DYNAMIC),
                pinned = dashboards(ShortcutManagerCompat.FLAG_MATCH_PINNED),
            )

        override suspend fun apply(plan: ShortcutPlan) {
            ShortcutManagerCompat.setDynamicShortcuts(context, plan.dynamic.map(::infoOf))
            if (plan.pinned.isNotEmpty()) {
                ShortcutManagerCompat.updateShortcuts(context, plan.pinned.map(::infoOf))
            }
            if (plan.disabled.isNotEmpty()) {
                val message = context.getString(R.string.surface_shortcut_gone)
                ShortcutManagerCompat.disableShortcuts(context, plan.disabled.map { it.id }, message)
            }
        }

        private fun dashboards(flag: Int): List<DashboardShortcut> =
            ShortcutManagerCompat
                .getShortcuts(context, flag)
                .filter { it.isEnabled }
                .mapNotNull { DashboardShortcut.parse(it.id, title = it.shortLabel.toString()) }

        private fun infoOf(shortcut: DashboardShortcut): ShortcutInfoCompat =
            ShortcutInfoCompat
                .Builder(context, shortcut.id)
                .setShortLabel(shortcut.title ?: context.getString(R.string.surface_shortcut_dashboard))
                .setIcon(IconCompat.createWithResource(context, R.drawable.surface_shortcut_dashboard))
                .setIntent(intents.open(shortcut.destination))
                .build()
    }
