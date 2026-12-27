package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class CommentInFunctionBodyTest {
    private val rule = CommentInFunctionBody(Config.empty)

    @Test
    fun `finds a comment in each kind of body`() {
        rule.assertFinds(
            """
            fun load() {
                // Loads the rows.
                rows()
            }
            """.trimIndent(),
            """
            fun load() {
                /* Loads the rows. */
                rows()
            }
            """.trimIndent(),
            """
            fun load() = run {
                rows() // Loads the rows.
            }
            """.trimIndent(),
            """
            val rows: Int
                get() {
                    // Counts the rows.
                    return 1
                }
            """.trimIndent(),
            correction = "Extract a named function",
        )
    }

    @Test
    fun `accepts a comment on a declaration`() {
        rule.assertAccepts(
            """
            // Loads the rows.
            fun load() = rows()
            """.trimIndent(),
            """
            /** Loads the rows. */
            fun load() = rows()
            """.trimIndent(),
            """
            class Table {
                // The API has no limit.
                val limit = 1
            }
            """.trimIndent(),
        )
    }
}
