package org.dr460nf1r3.dragoneye.core.ui.button

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable

/** What a button shows before its text, for example an icon. */
@Stable
internal fun interface ButtonMark {
    @Composable
    fun Content()
}
