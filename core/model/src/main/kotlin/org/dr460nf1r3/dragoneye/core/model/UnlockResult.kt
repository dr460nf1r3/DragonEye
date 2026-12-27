package org.dr460nf1r3.dragoneye.core.model

public sealed interface UnlockResult {
    public data object Unlocked : UnlockResult

    public sealed interface Refused : UnlockResult

    /** The user closed the prompt, or Android closed it with the app. */
    public data object Dismissed : Refused

    public data object NoScreenLock : Refused

    /** Nothing on the screen can show the prompt. */
    public data object NoPrompt : Refused

    /** Android gives the [message] in the language of the user. */
    public data class Failed(
        val message: String,
    ) : Refused
}
