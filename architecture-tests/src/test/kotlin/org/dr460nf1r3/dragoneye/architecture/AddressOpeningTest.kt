package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * An address from a server can lead anywhere, because each user who can edit there can write it. It opens only after
 * the user saw all of it.
 */
class AddressOpeningTest {
    // A comment can name the ways.
    private val KoFileDeclaration.code: String
        get() = text.lineSequence().filterNot { it.trimStart().startsWith("*") }.joinToString("\n")

    private val KoFileDeclaration.place: String get() = "$gradlePath/$name"

    @Test
    fun `only the confirmation of core ui opens an address`() {
        productionFiles
            .filterNot { it.place in EXCEPTIONS }
            .assertNone("Open a ServerAddress with addressOpener()") { WAY_OUT.containsMatchIn(it.code) }
    }

    @Test
    fun `each exception still needs to be one`() {
        val needed = productionFiles.filter { WAY_OUT.containsMatchIn(it.code) }.map { it.place }.toSet()

        assertEquals("Remove the exception", emptySet<String>(), EXCEPTIONS.keys - needed)
    }

    @Test
    fun `the confirmation is around the screens of the app`() {
        val users = filesIn(":app").filter { "AddressHost(" in it.code }.map { it.name }

        assertEquals("Without AddressHost a tap on an address ends the app", listOf("DragonEyeApp"), users)
    }

    private companion object {
        /** A link of Compose without a listener opens its address itself. */
        val WAY_OUT =
            Regex(
                """\b(LocalUriHandler|UriHandler|openUri|ACTION_VIEW|CustomTabsIntent|AuthTabIntent)\b""" +
                    """|\bLinkAnnotation\.Url\(""",
            )

        val EXCEPTIONS =
            mapOf(
                ":core:ui/AddressHost" to "the confirmation itself",
                ":core:ui/AddressOpener" to "leads the links of Compose to the confirmation",
                ":app/LoginBrowser" to "opens the login of the address that the user typed",
                ":update/UpdateNotification" to "opens the release page, whose address the app makes itself",
                ":app/LoginRedirect" to "reads the intent of the browser and opens nothing",
                ":app/Link" to "opens a screen of the app itself, from a target of the watch",
                ":wear:watch/GoogleWatchDataLayer" to "opens the app of the phone, at a target of the app",
            )
    }
}
