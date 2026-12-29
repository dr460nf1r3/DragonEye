package org.dr460nf1r3.dragoneye.core.transform.feature

import org.dr460nf1r3.dragoneye.core.dashboard.fields.CellValue

/** Puts a value into the options. The last argument is the color of a threshold. */
internal typealias OptionWriter = OptionsDraft.(CellValue, String) -> OptionsDraft

internal data class OptionHandler(
    val key: String,
    val defaultReducer: String = "lastNotNull",
    val write: OptionWriter = { _, _ -> this },
)
