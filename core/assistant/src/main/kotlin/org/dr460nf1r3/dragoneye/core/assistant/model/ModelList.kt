package org.dr460nf1r3.dragoneye.core.assistant.model

public sealed interface ModelList {
    public data class Known(
        val names: List<String>,
    ) : ModelList

    public data class Failed(
        val failure: ModelFailure,
    ) : ModelList
}
