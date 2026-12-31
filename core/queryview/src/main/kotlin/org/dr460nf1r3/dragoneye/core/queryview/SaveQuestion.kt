package org.dr460nf1r3.dragoneye.core.queryview

import androidx.compose.runtime.Composable

/** Asks for a name and saves the query with it. The question starts with the [firstName]. */
@Composable
public fun SaveQuestion(
    kept: KeptState,
    onSave: (name: String) -> Unit,
    onClose: () -> Unit,
    firstName: String = "",
) {
    SaveDialog(
        firstName = firstName,
        isKnown = kept.savedNames::contains,
        onSave = { name ->
            onClose()
            onSave(name)
        },
        onDismiss = onClose,
    )
}
