package org.dr460nf1r3.dragoneye.core.model

/**
 * The start of a name or a value of a label that the user only reads. It is as in [visibleName], but a backslash stays
 * as it is, because systemd writes one into the names of its units. Text that looks like the number of a sign is thus
 * the same as the sign.
 */
public fun visibleLabel(text: String): String = visibleName(text).replace(oldValue = """\\""", newValue = """\""")
