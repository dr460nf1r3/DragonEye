package org.dr460nf1r3.dragoneye.feature.dashboards.listing

/** One line of a list panel. */
internal interface ListingLine {
    val role: Role

    enum class Role {
        /** The panel never ends with a heading, because it has no use without the lines below it. */
        HEADING,

        /** A message between the entries, which the panel does not count. */
        NOTE,
        ENTRY,
    }
}
