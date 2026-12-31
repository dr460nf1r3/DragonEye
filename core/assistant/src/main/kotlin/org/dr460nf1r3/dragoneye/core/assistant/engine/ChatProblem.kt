package org.dr460nf1r3.dragoneye.core.assistant.engine

/** Why the app sent nothing. */
public enum class ChatProblem {
    /** There is no profile, or another user or another profile follows. */
    NO_PROFILE,

    /** The assistant is off for the profile. */
    OFF,

    /** The connection of the chat is gone or has another server now. Only a new chat can go on. */
    CONNECTION_CHANGED,
}
