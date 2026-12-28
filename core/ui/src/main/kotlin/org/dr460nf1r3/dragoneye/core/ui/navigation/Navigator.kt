package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.navigation3.runtime.NavKey

/** The app shell implements this, so a feature module can open a screen without the back stack. */
public interface Navigator {
    public fun open(key: NavKey)

    public fun back()
}
