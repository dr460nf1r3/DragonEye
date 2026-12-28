package org.dr460nf1r3.dragoneye.core.update

/** The app on this phone. It reads its own changelog only when the user asks for it. */
public class InstalledApp(
    public val version: ReleaseVersion,
    private val flavor: String,
    readChanges: () -> String,
) {
    public val changes: String by lazy(readChanges)

    /** The name that the APK of this flavor has on the release page. */
    public fun fileOf(version: ReleaseVersion): String = "dragoneye-$version-$flavor.apk"
}
