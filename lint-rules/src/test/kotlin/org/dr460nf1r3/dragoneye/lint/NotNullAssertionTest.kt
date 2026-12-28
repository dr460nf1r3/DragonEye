package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import org.junit.Test

class NotNullAssertionTest {
    private val rule = NotNullAssertion(Config.empty)

    @Test
    fun `finds a not-null assertion`() {
        rule.assertFinds(
            "fun length(name: String?) = name!!.length",
            correction = "Use a safe call or a typed error",
        )
    }

    @Test
    fun `accepts other operators`() {
        rule.assertAccepts(
            "fun length(name: String?) = name?.length ?: 0",
            "fun next(rows: Iterator<Int>, index: Int) = rows.count { index++ > 0 }",
            "fun isOpen(isClosed: Boolean) = !isClosed",
        )
    }
}
