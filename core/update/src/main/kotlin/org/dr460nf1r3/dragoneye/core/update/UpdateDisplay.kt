package org.dr460nf1r3.dragoneye.core.update

/** The notification about a new version. */
public interface UpdateDisplay {
    /** Makes the notifications possible, so the user finds them in the system settings. */
    public fun open()

    /** Without the permission for notifications this has no effect. */
    public fun announce(version: ReleaseVersion)

    /** Removes the notification, for example after the update. */
    public fun withdraw()

    /** Removes the notification and its place in the system settings. */
    public fun close()
}
