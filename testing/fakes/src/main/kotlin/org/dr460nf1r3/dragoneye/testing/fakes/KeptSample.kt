package org.dr460nf1r3.dragoneye.testing.fakes

import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.kept.KeptKind
import org.junit.Assert.assertEquals

/**
 * Reads the committed file `kept/<name>-<version>.json` with the [kind] and writes it again. The file must have
 * each field that the phone keeps.
 */
fun assertFormatIsStable(kind: KeptKind<*>) {
    val file = "/kept/${kind.name}-${kind.version}.json"
    val sample = checkNotNull(object {}.javaClass.getResource(file)) { "Add the sample $file" }.readText()
    val message = "The format of $file changed. Increase the version of the kind"
    assertEquals(message, Json.parseToJsonElement(sample), Json.parseToJsonElement(kind.rewrite(sample)))
}

private fun <T> KeptKind<T>.rewrite(text: String): String = encode(decode(text))
