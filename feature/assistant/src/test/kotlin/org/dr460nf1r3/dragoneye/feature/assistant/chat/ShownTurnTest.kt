package org.dr460nf1r3.dragoneye.feature.assistant.chat

import org.dr460nf1r3.dragoneye.core.assistant.chat.ChatTurn
import org.dr460nf1r3.dragoneye.core.assistant.chat.TurnEnd
import org.dr460nf1r3.dragoneye.core.ui.markdown.formattedText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class ShownTurnTest {
    /** A long answer would otherwise be read again for each of its pieces. */
    @Test
    fun `a new piece reads only the text that is open`() {
        val turn = ChatTurn("Why?", texts = listOf("First", "Second"), partial = "Thi")
        val before = turn.shown()

        val after = turn.copy(partial = "Third").shown(before)

        assertSame(before.texts[0], after.texts[0])
        assertSame(before.texts[1], after.texts[1])
        assertEquals(formattedText("Third"), after.texts[2])
        assertSame(after, after.turn.shown(after))
    }

    @Test
    fun `an open mark is hidden only while the text arrives`() {
        val turn = ChatTurn("Why?", partial = "The disk **is")

        assertEquals(formattedText("The disk **is**"), turn.shown().texts.single())
        assertEquals(
            formattedText("The disk **is"),
            turn
                .copy(end = TurnEnd.Stopped)
                .shown()
                .texts
                .single(),
        )
        assertTrue(
            turn
                .copy(partial = "**")
                .shown()
                .texts
                .isEmpty(),
        )
    }
}
