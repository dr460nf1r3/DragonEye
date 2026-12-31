package org.dr460nf1r3.dragoneye.core.ui.markdown

import androidx.compose.runtime.Immutable

/** A block of code in a text. The [language] is the one that the author wrote, or empty. */
@Immutable
public data class CodeText(
    val text: String,
    val language: String = "",
)
