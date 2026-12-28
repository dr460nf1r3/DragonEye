package org.dr460nf1r3.dragoneye.core.dashboard.links

import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ReferencedValue
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.ValueFormat
import org.dr460nf1r3.dragoneye.core.dashboard.interpolation.replaceReferences
import org.dr460nf1r3.dragoneye.core.dashboard.model.DataLink
import org.dr460nf1r3.dragoneye.core.dashboard.model.VariableOption

/**
 * The link for one value. The [valueOf] gives the text for a name and its path, for example `__value` and `raw`. A
 * reference without a text stays as it is.
 */
public fun DataLink.filledWith(valueOf: (name: String, path: String?) -> String?): DataLink =
    DataLink(
        title = title.filledWith(ValueFormat.GLOB, valueOf),
        url = url.filledWith(ValueFormat.URIENCODE, valueOf),
    )

private fun String.filledWith(
    default: ValueFormat,
    valueOf: (name: String, path: String?) -> String?,
): String =
    replaceReferences(this) { reference ->
        valueOf(reference.name, reference.path)?.let { text ->
            val value =
                ReferencedValue(
                    name = reference.name,
                    options = listOf(VariableOption(text = text, value = text)),
                    isAll = false,
                    isList = false,
                    isPattern = false,
                    allText = null,
                )
            if (reference.format == null) default.format(value) else ValueFormat.format(reference.format, value)
        }
    }
