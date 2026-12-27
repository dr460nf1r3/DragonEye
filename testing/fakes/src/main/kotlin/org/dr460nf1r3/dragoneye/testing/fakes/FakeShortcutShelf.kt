package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.surface.PublishedShortcuts
import org.dr460nf1r3.dragoneye.core.surface.ShortcutPlan
import org.dr460nf1r3.dragoneye.core.surface.ShortcutShelf

class FakeShortcutShelf(
    var shortcuts: PublishedShortcuts = PublishedShortcuts(),
) : ShortcutShelf {
    override suspend fun published(): PublishedShortcuts = shortcuts

    override suspend fun apply(plan: ShortcutPlan) {
        shortcuts = PublishedShortcuts(dynamic = plan.dynamic, pinned = plan.pinned)
    }
}
