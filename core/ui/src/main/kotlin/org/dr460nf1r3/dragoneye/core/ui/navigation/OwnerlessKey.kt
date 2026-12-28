package org.dr460nf1r3.dragoneye.core.ui.navigation

import androidx.navigation3.runtime.NavKey

/**
 * A screen that stays open when a profile gets another user, because the user signs in there. It must not hold a value
 * of a server for longer than the session. Each other screen starts again for the next user.
 */
public interface OwnerlessKey : NavKey
