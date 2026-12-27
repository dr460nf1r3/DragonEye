package org.dr460nf1r3.dragoneye.core.surface

public interface ShortcutShelf {
    public suspend fun published(): PublishedShortcuts

    public suspend fun apply(plan: ShortcutPlan)
}
