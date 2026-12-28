package org.dr460nf1r3.dragoneye.buildlogic

private const val PART_SIZE = 100
private val VERSION_NAME = Regex("""(\d+)\.(\d{1,2})\.(\d{1,2})""")

/** Android needs a number that grows with each release, and the version name is its only source. */
internal fun versionCodeOf(versionName: String): Int {
    val match =
        requireNotNull(VERSION_NAME.matchEntire(versionName)) {
            "versionName \"$versionName\" must be MAJOR.MINOR.PATCH, with MINOR and PATCH below 100"
        }
    val (major, minor, patch) = match.destructured
    return (major.toInt() * PART_SIZE + minor.toInt()) * PART_SIZE + patch.toInt()
}
