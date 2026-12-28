package org.dr460nf1r3.dragoneye.feature.logs.editor

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.logs.logql.BuilderQuery
import org.dr460nf1r3.dragoneye.feature.logs.editor.LogDraft.Mode
import org.dr460nf1r3.dragoneye.feature.logs.navigation.LogSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

private const val SIMPLE = """{job="node"}"""
private const val PARSED = """{job="node"} | json"""

class LogDraftTest {
    @Test
    fun `a query opens in the builder if it can show it, and else as text`() {
        assertEquals(Mode.BUILDER, LogDraft.forSearch(null).mode)
        assertEquals(Mode.BUILDER, LogDraft.forSearch(LogSearch(SIMPLE)).mode)
        assertEquals(Mode.CODE, LogDraft.forSearch(LogSearch(PARSED)).mode)
    }

    @Test
    fun `a change of the mode keeps the text`() {
        val draft = LogDraft.forSearch(LogSearch(SIMPLE))

        val code = draft.switchedTo(Mode.CODE)

        assertEquals(SIMPLE to Mode.CODE, code.expression to code.mode)
        assertEquals(draft, code.switchedTo(Mode.BUILDER))
    }

    @Test
    fun `the builder does not open for a text that it cannot show`() {
        val draft = LogDraft.forSearch(LogSearch(PARSED))

        assertEquals(draft, draft.switchedTo(Mode.BUILDER))
    }

    @Test
    fun `the field stays open while the user writes, also when the builder can show the text`() {
        val draft = LogDraft(mode = Mode.CODE)

        assertEquals(Mode.CODE, draft.typed(SIMPLE).mode)
        assertEquals("The field already has the text", draft.revision, draft.typed(SIMPLE).revision)
    }

    @Test
    fun `another text keeps the mode if it can show the text`() {
        val code = LogDraft(mode = Mode.CODE).replaced(SIMPLE)
        val builder = LogDraft().replaced(SIMPLE)

        assertEquals(listOf(Mode.CODE, Mode.BUILDER), listOf(code.mode, builder.mode))
        assertEquals(Mode.CODE, builder.replaced(PARSED).mode)
        assertEquals("The field must show the new text", builder.revision + 1, builder.replaced(PARSED).revision)
    }

    @Test
    fun `the builder writes the text`() {
        val query = BuilderQuery(matchers = listOf(LabelMatcher(name = "job", value = "node")))

        assertEquals(SIMPLE, LogDraft().built(query).expression)
        assertEquals("", LogDraft().built(query).built(BuilderQuery()).expression)
    }

    @Test
    fun `the builder needs a matcher that Loki accepts, and Loki reads each text`() {
        val open = """{job=~".*"}"""

        assertEquals(false, LogDraft().isRunnable())
        assertEquals(false, LogDraft(open).isRunnable())
        assertEquals(true, LogDraft(SIMPLE).isRunnable())
        assertEquals(true, LogDraft(open, mode = Mode.CODE).isRunnable())
        assertEquals(false, LogDraft(" ", mode = Mode.CODE).isRunnable())
        assertNull(LogDraft(PARSED).builder())
    }
}
