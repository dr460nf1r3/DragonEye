package org.dr460nf1r3.dragoneye.architecture

import org.junit.Test

/** A text of a server can be made to end the app, so each kind of it has one way in, which has the limits. */
class ForeignTextTest {
    @Test
    fun `only one function opens an address in the browser`() {
        productionFiles.assertNone("Open the page with confirmedOpener of core:ui") {
            it.name !in setOf("AddressConfirmation", "Browser") && Regex("""\bopenUri\b""").containsMatchIn(it.text)
        }
    }

    @Test
    fun `only one function reads JSON of any form`() {
        productionFiles.assertNone("Read the text with jsonIn of core:model") {
            it.name != "NestedJson" && it.gradlePath !in OWN_ANSWERS && "parseToJsonElement" in it.text
        }
    }

    private companion object {
        val OWN_ANSWERS = setOf(RELAY, TEST_STACK)
    }
}
