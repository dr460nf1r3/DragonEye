package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Rule
import dev.detekt.test.lint
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

internal fun Rule.assertFinds(
    vararg snippets: String,
    correction: String,
) {
    snippets.forEach { snippet ->
        val messages = lint(snippet, compile = false).map { it.message }
        assertEquals("Findings in $snippet: $messages", 1, messages.size)
        assertTrue("${messages.single()} does not name the correction", correction in messages.single())
    }
}

internal fun Rule.assertAccepts(vararg snippets: String) {
    snippets.forEach { snippet ->
        assertEquals("Findings in $snippet", emptyList<String>(), lint(snippet, compile = false).map { it.message })
    }
}
