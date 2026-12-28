package org.dr460nf1r3.dragoneye.core.update

import kotlinx.serialization.Serializable

/** The version of a release, which has the same limits as the `versionCode` of the build. */
@Serializable
public data class ReleaseVersion(
    val major: Int,
    val minor: Int,
    val patch: Int,
) : Comparable<ReleaseVersion> {
    /** The page for the user. Its address never comes from an answer. */
    public val page: String get() = "https://github.com/$PROJECT/releases/tag/$this"

    override fun compareTo(other: ReleaseVersion): Int =
        compareValuesBy(
            a = this,
            b = other,
            selectors = arrayOf(ReleaseVersion::major, ReleaseVersion::minor, ReleaseVersion::patch),
        )

    override fun toString(): String = "$major.$minor.$patch"

    public companion object {
        private val FORM = Regex("""(0|[1-9][0-9]{0,4})\.(0|[1-9][0-9]?)\.(0|[1-9][0-9]?)""")

        /** Null if no release can have this version. The text becomes a part of an address, so the form is strict. */
        public fun parse(text: String): ReleaseVersion? {
            val (major, minor, patch) = FORM.matchEntire(text)?.destructured ?: return null
            return ReleaseVersion(major = major.toInt(), minor = minor.toInt(), patch = patch.toInt())
        }
    }
}

/** False if there can be a version between this one and the [older] one. */
public fun ReleaseVersion.isNextAfter(older: ReleaseVersion): Boolean =
    this == older.copy(patch = older.patch + 1) ||
        this == ReleaseVersion(major = older.major, minor = older.minor + 1, patch = 0) ||
        this == ReleaseVersion(major = older.major + 1, minor = 0, patch = 0)
