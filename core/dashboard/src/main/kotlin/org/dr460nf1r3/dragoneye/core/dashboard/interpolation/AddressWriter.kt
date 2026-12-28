package org.dr460nf1r3.dragoneye.core.dashboard.interpolation

private val COMPLETE = setOf(ValueFormat.PERCENTENCODE, ValueFormat.CUSTOMQUERYPARAM)

/**
 * Writes the address of a link. The value of a variable is one part of it, and only the format `raw` can add several
 * parts. The author of the dashboard decides that, so a free value has the codes there too. The text of a field or a
 * global name can be a complete address, as in Grafana.
 */
internal class AddressWriter(
    private val values: Interpolation,
) : TextWriter(ValueFormat.URIENCODE::format, values.zone) {
    override fun textOf(
        value: ReferencedValue,
        reference: Reference,
    ): String {
        val name = reference.format
        val format = name?.let(ValueFormat::named)
        val isRaw = format == ValueFormat.RAW && !value.isFree
        return when {
            isRaw || reference.name !in values.variables || format == ValueFormat.QUERYPARAM -> {
                super
                    .textOf(value, reference)
            }

            value.fixedText != null -> {
                encode(fixedText(value))
            }

            format in COMPLETE -> {
                super.textOf(value, reference)
            }

            name == null || format == ValueFormat.URIENCODE -> {
                ValueFormat.PERCENTENCODE.format(value)
            }

            else -> {
                encode(formatted(value, name, zone))
            }
        }
    }

    // The text for "All" can have references of its own, which must get their values before the codes.
    private fun fixedText(value: ReferencedValue): String =
        value.fixedText.orEmpty().let { text ->
            values.without(value.name).replaceOrNull(text, ValueFormat.GLOB) ?: text
        }
}
