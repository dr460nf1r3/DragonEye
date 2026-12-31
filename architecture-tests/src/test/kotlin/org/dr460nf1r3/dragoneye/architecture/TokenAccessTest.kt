package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.KoReturnProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import org.junit.Test

/**
 * The tokens and passwords never leave `core:auth`. The other modules use `AuthenticatedHttp`, which adds the token
 * itself.
 */
class TokenAccessTest {
    @Test
    fun `only core auth reads or writes tokens`() {
        productionFiles.assertNone("Send the request with AuthenticatedHttp") {
            !it.ownsTokens() && TOKEN.containsMatchIn(it.text)
        }
    }

    /** A compatible model server gets the key of the user in this header. The key is no login of the stack. */
    @Test
    fun `only core auth and the client of a model write the header of a login`() {
        productionFiles.assertNone("Send the request with AuthenticatedHttp") {
            !it.ownsTokens() && it.gradlePath != ":data:assistant" && HEADER.containsMatchIn(it.text)
        }
    }

    /** A function that takes a token and gives the result of the login is the way in, not a way out. */
    @Test
    fun `core auth has no public token or password`() {
        filesIn(":core:auth")
            .flatMap { it.declarations(includeNested = true) }
            .filterIsInstance<KoNameProvider>()
            .assertNone("Make the secret internal") { declaration ->
                declaration is KoVisibilityModifierProvider &&
                    declaration.hasPublicModifier &&
                    SECRET.containsMatchIn(declaration.name) &&
                    (declaration as? KoReturnProvider)?.returnType?.name != "LoginResult"
            }
    }

    @Test
    fun `only core auth and core device use the sealed storage`() {
        productionFiles.assertNone("Keep settings in a DataStore of core:device") { file ->
            file.gradlePath !in SEALED_STORAGE_USERS &&
                file.importsAnyOf("org.dr460nf1r3.dragoneye.core.auth.SealedStorage")
        }
    }

    private fun KoFileDeclaration.ownsTokens() = gradlePath in TOKEN_OWNERS

    private companion object {
        val TOKEN_OWNERS = setOf(":core:auth", RELAY, TEST_STACK)
        val SEALED_STORAGE_USERS = setOf(":core:auth", ":core:device", ":testing:fakes")
        val SECRET = Regex("(token|password|credential|secret)$", RegexOption.IGNORE_CASE)

        /** The type `BearerToken` of a profile only says which token Grafana gets. */
        val TOKEN = Regex("""\b(access|refresh|id|bearer)_?[tT]oken|(Access|Refresh|Id|[a-z]Bearer)Token""")
        val HEADER = Regex(""""([aA]uthorization|Bearer)\b""")
    }
}
