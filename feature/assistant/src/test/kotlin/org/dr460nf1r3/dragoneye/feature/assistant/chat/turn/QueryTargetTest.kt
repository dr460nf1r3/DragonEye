package org.dr460nf1r3.dragoneye.feature.assistant.chat.turn

import androidx.compose.runtime.getValue
import org.dr460nf1r3.dragoneye.core.assistant.tool.StepTarget
import org.dr460nf1r3.dragoneye.core.query.console.ConsoleQuery
import org.dr460nf1r3.dragoneye.core.query.log.QueryLanguage
import org.dr460nf1r3.dragoneye.core.ui.markdown.CodeText
import org.dr460nf1r3.dragoneye.feature.assistant.chat.FULL_DISK
import org.dr460nf1r3.dragoneye.feature.assistant.chat.HOUR
import org.dr460nf1r3.dragoneye.feature.assistant.chat.STEPS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueryTargetTest {
    @Test
    fun `a query that the assistant read opens with its period, also without a language`() {
        assertEquals(STEPS[1].target, targetOf(CodeText("$FULL_DISK\n"), STEPS))
    }

    @Test
    fun `another query opens by the language that the model wrote`() {
        val console = ConsoleQuery("up", ConsoleQuery.Mode.GRAPH)
        val rate = "rate({job=\"node\"}[5m])"

        assertEquals(StepTarget.Console(console), targetOf(CodeText(text = "up", language = "PromQL"), STEPS))
        assertEquals(
            StepTarget.Logs("{job=\"node\"}", HOUR),
            targetOf(CodeText(text = "{job=\"node\"}", language = "logql"), STEPS),
        )
        assertEquals(
            StepTarget.Console(console.copy(expression = rate, language = QueryLanguage.LOGQL)),
            targetOf(CodeText(text = rate, language = "logql"), STEPS),
        )
    }

    @Test
    fun `other code has no button`() {
        assertNull(targetOf(CodeText(text = "systemctl restart postgresql", language = "sh"), STEPS))
        assertNull(targetOf(CodeText("Backups"), STEPS))
        assertNull(targetOf(CodeText(text = " ", language = "promql"), STEPS))
    }
}
