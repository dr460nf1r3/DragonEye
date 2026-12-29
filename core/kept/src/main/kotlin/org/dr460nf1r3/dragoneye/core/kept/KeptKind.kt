package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json

/**
 * One type of data that the phone keeps. A change of the format needs another [version], because the store deletes an
 * entry of another one. A new field with a default value is not such a change.
 */
public class KeptKind<T>(
    public val name: String,
    public val version: Int,
    private val serializer: KSerializer<T>,
    /** True if the store can delete the oldest entries when all entries together need too much storage. */
    public val isEvictable: Boolean = false,
    /** Removes what the phone must not keep and what is too large. Each write goes through it. */
    private val trim: (T) -> T = { it },
) {
    public fun encode(value: T): String = FORMAT.encodeToString(serializer, trim(value))

    /** Throws an `IllegalArgumentException` if the [text] has another format. */
    public fun decode(text: String): T = FORMAT.decodeFromString(serializer, text)

    private companion object {
        /** A query result can have NaN and infinite values, which JSON does not have. */
        val FORMAT =
            Json {
                allowSpecialFloatingPointValues = true
                ignoreUnknownKeys = true
            }
    }
}
