package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

import java.time.ZoneId

/** Collects a text with the values of its references. The [default] is for a reference without a format. */
internal open class TextWriter(
    private val default: (ReferencedValue) -> String,
    protected val zone: ZoneId,
) {
    private val text = StringBuilder()

    /** Adds a piece as the result has it. */
    open fun write(text: String) {
        this.text.append(text)
    }

    /** What the [reference] gives, as this text needs it. */
    open fun textOf(
        value: ReferencedValue,
        reference: Reference,
    ): String = reference.format?.let { formatted(value, it, zone) } ?: default(value)

    /** The [text] is a part of an address, so it is already complete. */
    open fun addressOf(
        text: String,
        reference: Reference,
    ): String = text

    override fun toString(): String = text.toString()
}
