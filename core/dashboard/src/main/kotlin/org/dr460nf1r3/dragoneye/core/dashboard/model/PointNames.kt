package org.dr460nf1r3.dragoneye.core.dashboard.model

/** The names `__value`, `__data`, `__series` and `__field`, which only exist in the links of a point. */
public fun interface PointNames {
    /** Null if the point does not have the [name]. The reference then stays in the text. */
    public fun textOf(
        name: String,
        path: List<String>,
    ): String?
}
