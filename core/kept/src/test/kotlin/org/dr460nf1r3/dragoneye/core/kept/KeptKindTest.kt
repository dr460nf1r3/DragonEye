package org.dr460nf1r3.dragoneye.core.kept

import kotlinx.serialization.Serializable
import kotlinx.serialization.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class KeptKindTest {
    private val kind = KeptKind(name = "sample", version = 1, serializer = serializer<Sample>())

    @Test
    fun `keeps the values that JSON does not have`() {
        val sample = Sample(listOf(1.5, Double.NaN, Double.POSITIVE_INFINITY), note = "x")

        assertEquals(sample, kind.decode(kind.encode(sample)))
    }

    /** An older app after a downgrade, and a newer one, both read what the other wrote. */
    @Test
    fun `an unknown field and a missing optional one are no other format`() {
        assertEquals(Sample(listOf(1.0)), kind.decode("""{"values":[1.0],"later":true}"""))
    }

    @Test
    fun `another format is an error that the store can catch`() {
        listOf("{}", "no JSON", """{"values":"text"}""").forEach { text ->
            assertThrows(IllegalArgumentException::class.java) { kind.decode(text) }
        }
    }

    @Serializable
    private data class Sample(
        val values: List<Double>,
        val note: String = "",
    )
}
