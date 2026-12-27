package org.dr460nf1r3.dragoneye.surface.setup

/** Which widget the user sets up. */
internal data class SetupRequest(
    val widget: Int,
    val kind: Kind,
) {
    enum class Kind { ALERTS, STAT }
}
