package org.dr460nf1r3.dragoneye.core.queryview

import androidx.lifecycle.SavedStateHandle
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SavedDraftTest {
    private val saved = SavedStateHandle()

    @Test
    fun `the text and the last run are there again after the end of the process`() {
        val before = open(first = "up")
        assertNull(before.lastRun)
        before.write("down")
        before.lastRun = "up"

        val after = open(first = "other")

        assertEquals("down" to "up", after.query.value to after.lastRun)
    }

    @Test
    fun `a run can be forgotten`() {
        open(first = "up").run {
            lastRun = "up"
            lastRun = null
        }

        assertNull(open(first = "up").lastRun)
    }

    @Test
    fun `only a written query is kept, also if it is the first one`() {
        val before = open(first = "up")
        assertFalse(before.isKept)

        before.write("up")

        assertTrue(open(first = "other").isKept)
    }

    private fun open(first: String) = SavedDraft(saved, String.serializer(), first)
}
