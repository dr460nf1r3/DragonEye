package org.dr460nf1r3.dragoneye.core.update

public sealed interface ReleaseAnswer {
    public data class Found(
        val release: Release,
    ) : ReleaseAnswer

    public data class Failed(
        val failure: CheckFailure,
    ) : ReleaseAnswer
}
