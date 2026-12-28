package org.dr460nf1r3.dragoneye.core.surface

public data class ShortcutPlan(
    /**
     * Replaces all shortcuts of the long press on the icon that are not in the manifest. The app reads the list of
     * dashboards only when the user opens it, and the old shortcuts stay until then.
     */
    val dynamic: List<DashboardShortcut>,
    /** Pinned shortcuts with the title that they must have now. */
    val pinned: List<DashboardShortcut>,
    /** Pinned shortcuts of a deleted profile. An app cannot remove them, so they only say that they do not work. */
    val disabled: List<DashboardShortcut>,
) {
    internal companion object {
        // Android shows four or five in total.
        private const val MAX_DYNAMIC = 4

        fun from(
            facts: ShortcutFacts,
            published: PublishedShortcuts,
        ): ShortcutPlan {
            val (kept, disabled) = published.pinned.partition { it.profile in facts.profiles }
            return ShortcutPlan(
                dynamic = facts.dynamic(published.dynamic),
                pinned = kept.map { it.copy(title = facts.titleOf(it)) },
                disabled = disabled,
            )
        }

        private fun ShortcutFacts.dynamic(old: List<DashboardShortcut>): List<DashboardShortcut> {
            val known = active?.let(dashboards::get)
            return when {
                isAppLocked || active == null -> {
                    emptyList()
                }

                known == null -> {
                    old.filter { it.profile == active }
                }

                else -> {
                    known
                        .asSequence()
                        .filter { it.isStarred }
                        .sortedBy { it.title.lowercase() }
                        .take(MAX_DYNAMIC)
                        .map { DashboardShortcut(profile = active, uid = it.uid, title = it.title) }
                        .toList()
                }
            }
        }

        private fun ShortcutFacts.titleOf(shortcut: DashboardShortcut): String? {
            val known = dashboards[shortcut.profile]?.find { it.uid == shortcut.uid }?.title
            return if (isAppLocked) null else known ?: shortcut.title
        }
    }
}
