package org.dr460nf1r3.dragoneye.core.assistant

import java.time.Duration

/** The limits of the assistant. They are start values, and nobody measured them yet. */
public object AssistantLimits {
    /** After this many rounds of tools for one question, the user decides if the model goes on. */
    public const val TOOL_ROUNDS: Int = 20

    /** With the marks around the result and the notice about the missing part. */
    public const val RESULT_CHARACTERS: Int = 16_000
    public const val LOG_LINES: Int = 200
    public const val SERIES: Int = 20

    /** For each series. */
    public const val POINTS: Int = 60

    /** The entries of a list or of a table without a time axis. */
    public const val ROWS: Int = 200

    /** A longer text of the model is no suggestion, because the user has to read all of it on the card. */
    public const val FREE_TEXT_CHARACTERS: Int = 1_000
    public const val KEPT_CHATS: Int = 20

    /** The longest time for the answer to a free query. */
    public val FREE_QUERY_TIME: Duration = Duration.ofSeconds(30)

    /** The longest time in which a model server gives no sign during an answer. */
    public val TIME_WITHOUT_SIGN: Duration = Duration.ofMinutes(5)

    /** After it, the app checks a suggestion again before the user can confirm it. */
    public val SUGGESTION_LIFE: Duration = Duration.ofMinutes(15)
}
