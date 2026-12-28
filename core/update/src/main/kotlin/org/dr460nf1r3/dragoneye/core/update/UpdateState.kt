package org.dr460nf1r3.dragoneye.core.update

import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

/** The answer of the user and the result of the last check that succeeded. */
@Serializable
public data class UpdateState(
    val choice: UpdateChoice = UpdateChoice.UNANSWERED,
    val latest: Release? = null,
    @Serializable(InstantSerializer::class)
    val checkedAt: Instant? = null,
    /** The version that has had its notification. */
    val announced: ReleaseVersion? = null,
    /** The installed version whose changes the user had the chance to read. */
    val known: ReleaseVersion? = null,
) {
    public val isOn: Boolean get() = choice == UpdateChoice.ON
}
