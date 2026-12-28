package org.dr460nf1r3.dragoneye.data.alertmanager

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.dr460nf1r3.dragoneye.core.alerts.Silence
import org.dr460nf1r3.dragoneye.core.alerts.SilenceId
import org.dr460nf1r3.dragoneye.core.alerts.SilenceState
import org.dr460nf1r3.dragoneye.core.model.InstantSerializer
import java.time.Instant

@Serializable
internal data class SilenceAnswer(
    private val id: String,
    private val matchers: List<MatcherFields>,
    @Serializable(InstantSerializer::class)
    private val startsAt: Instant,
    @Serializable(InstantSerializer::class)
    private val endsAt: Instant,
    private val createdBy: String,
    private val comment: String,
    private val annotations: Map<String, String> = emptyMap(),
    private val status: Status,
) {
    fun toSilence(): Silence =
        Silence(
            id = SilenceId(id),
            matchers = matchers.map { it.toMatcher() },
            start = startsAt,
            end = endsAt,
            creator = createdBy,
            comment = comment,
            annotations = annotations,
            state = status.state.meaning,
        )

    @Serializable
    data class Status(
        val state: State,
    )

    @Serializable
    enum class State(
        val meaning: SilenceState,
    ) {
        @SerialName("pending")
        PENDING(SilenceState.PENDING),

        @SerialName("active")
        ACTIVE(SilenceState.ACTIVE),

        @SerialName("expired")
        EXPIRED(SilenceState.EXPIRED),
    }
}
