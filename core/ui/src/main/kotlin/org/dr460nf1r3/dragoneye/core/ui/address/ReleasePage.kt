package org.dr460nf1r3.dragoneye.core.ui.address

import org.dr460nf1r3.dragoneye.core.update.ReleaseVersion

/** The release page of this project. The app makes its address itself, so there is nothing that the user must check. */
public data class ReleasePage(
    val version: ReleaseVersion,
) : Address
