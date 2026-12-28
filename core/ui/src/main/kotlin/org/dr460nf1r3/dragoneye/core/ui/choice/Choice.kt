package org.dr460nf1r3.dragoneye.core.ui.choice

/** One entry of a list of [Choices]. The [tag] is the test tag of its row. */
public data class Choice<T>(
    public val value: T,
    public val name: String,
    public val explanation: String? = null,
    public val tag: String? = null,
)
