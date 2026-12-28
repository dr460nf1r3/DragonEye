package org.dr460nf1r3.dragoneye.core.transform

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.dr460nf1r3.dragoneye.core.dashboard.model.PanelData
import org.dr460nf1r3.dragoneye.core.dashboard.model.Transformation
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.junit.Assert.assertEquals
import org.junit.Test

private const val SLOW = "/(?<a>x+x+)+y/"
private val TEXT = "x".repeat(100)

/** Data that looks correct although an expression had no effect would be worse than no data. */
class RegexProblemTest {
    private val frames = listOf(frameOf(texts(TEXT, TEXT), name = TEXT))

    @Test
    fun `an expression that the app cannot read is the error of its step`() {
        USES.forEach { (id, options) ->
            assertEquals(id, "The app cannot read the regular expression /(/.", frames.problemOf(id, options("/(/")))
        }
    }

    @Test(timeout = 10_000)
    fun `an expression that takes too long is the error of its step`() {
        USES.forEach { (id, options) ->
            assertEquals(id, "The regular expression $SLOW takes too long.", frames.problemOf(id, options(SLOW)))
        }
    }

    @Test(timeout = 10_000)
    fun `the filter of the frames has the same errors`() {
        val reasons =
            listOf("byName" to "/(/", "byRefId" to "/(/", "byName" to SLOW).map { (id, pattern) ->
                val filter = Json.parseToJsonElement("""{"id": "$id", "options": "$pattern"}""").jsonObject
                val step =
                    Transformation(id = "reduce", options = Json.parseToJsonElement("{}").jsonObject, filter = filter)
                val outcome = panelTransformer().transform(PanelData(frames, emptyMap()), listOf(step), UTC_ZONES)
                ((outcome as Outcome.Failure).error as StackError.TransformationFailed).reason
            }

        val unreadable = "The app cannot read the regular expression /(/."
        assertEquals(listOf(unreadable, unreadable, "The regular expression $SLOW takes too long."), reasons)
    }

    private companion object {
        val USES: Map<String, (String) -> String> =
            mapOf(
                "renameByRegex" to { regex -> """{"regex": "$regex", "renamePattern": "$1"}""" },
                "filterFieldsByName" to { regex -> """{"include": {"pattern": "$regex"}}""" },
                "extractFields" to { regex -> """{"source": "$TEXT", "format": "regexp", "regExp": "$regex"}""" },
                "filterByValue" to { regex ->
                    val config = """{"id": "regex", "options": {"value": "${regex.trim('/')}"}}"""
                    """{"filters": [{"fieldName": "$TEXT", "config": $config}]}"""
                },
            )
    }
}
