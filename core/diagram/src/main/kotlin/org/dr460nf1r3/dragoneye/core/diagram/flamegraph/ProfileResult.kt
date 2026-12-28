package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

internal sealed interface ProfileResult {
    data class Read(
        val profile: Profile,
    ) : ProfileResult

    data class MissingField(
        val name: String,
    ) : ProfileResult

    data class NoNumbers(
        val name: String,
    ) : ProfileResult
}
