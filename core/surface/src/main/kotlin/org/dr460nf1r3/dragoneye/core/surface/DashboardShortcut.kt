package org.dr460nf1r3.dragoneye.core.surface

import org.dr460nf1r3.dragoneye.core.model.ProfileId

/** A shortcut to one dashboard. The [title] is null while the app lock is on, or if the app does not know it. */
public data class DashboardShortcut(
    val profile: ProfileId,
    val uid: String,
    val title: String?,
) {
    /** Android keeps it for a shortcut on the home screen, so another format breaks the shortcuts that users have. */
    val id: String get() = listOf(PREFIX, profile.value, uid).joinToString(SEPARATOR)

    val destination: SurfaceDestination.Dashboard get() = SurfaceDestination.Dashboard(profile, uid)

    public companion object {
        private const val PREFIX = "dashboard"
        private const val SEPARATOR = "/"
        private const val PARTS = 3

        /** Null for a shortcut that is not to a dashboard. */
        public fun parse(
            id: String,
            title: String?,
        ): DashboardShortcut? {
            val parts = id.split(SEPARATOR, limit = PARTS)
            return if (parts.size == PARTS && parts[0] == PREFIX) {
                DashboardShortcut(profile = ProfileId(parts[1]), uid = parts[2], title = title)
            } else {
                null
            }
        }
    }
}
