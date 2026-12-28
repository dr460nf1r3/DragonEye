package org.dr460nf1r3.dragoneye.feature.settings.form

internal data class ProfileFormActions(
    val onChange: (ProfileForm) -> Unit = {},
    /** Gets the token of the relay that the user typed. */
    val onSave: (String) -> Unit = {},
    val onSkipRelay: () -> Unit = {},
    /** The user answered the question about the local network. */
    val onContinue: () -> Unit = {},
    /** Null when the list of the profiles is next to the form. */
    val onBack: (() -> Unit)? = null,
)
