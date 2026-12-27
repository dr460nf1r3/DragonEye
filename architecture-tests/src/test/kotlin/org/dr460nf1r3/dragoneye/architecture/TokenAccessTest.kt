package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoFileDeclaration
import com.lemonappdev.konsist.api.provider.KoNameProvider
import com.lemonappdev.konsist.api.provider.modifier.KoVisibilityModifierProvider
import org.junit.Test

/** The tokens never leave `core:auth`. The other modules use `AuthenticatedHttp`, which adds the token itself. */
class TokenAccessTest {
    @Test
    fun `only core auth reads or writes tokens`() {
        productionFiles.assertNone("Send the request with AuthenticatedHttp") {
            !it.ownsTokens() && TOKEN.containsMatchIn(it.text)
        }
    }

    @Test
    fun `core auth has no public token`() {
        filesIn(":core:auth")
            .flatMap { it.declarations(includeNested = true) }
            .filterIsInstance<KoNameProvider>()
            .assertNone("Make the token internal") { declaration ->
                declaration is KoVisibilityModifierProvider &&
                    declaration.hasPublicModifier &&
                    declaration.name.endsWith("token", ignoreCase = true)
            }
    }

    @Test
    fun `only core auth and core device use the sealed storage`() {
        productionFiles.assertNone("Keep settings in a DataStore of core:device") { file ->
            file.gradlePath !in SEALED_STORAGE_USERS &&
                file.importsAnyOf("org.dr460nf1r3.dragoneye.core.auth.SealedStorage")
        }
    }

    private fun KoFileDeclaration.ownsTokens() = gradlePath == ":core:auth" || gradlePath == TEST_STACK

    private companion object {
        val SEALED_STORAGE_USERS = setOf(":core:auth", ":core:device", ":testing:fakes")
        val TOKEN =
            Regex(
                """\b(access|refresh|id|bearer)_?[tT]oken|(Access|Refresh|Id|Bearer)Token""" +
                    """|"([aA]uthorization|Bearer)\b""",
            )
    }
}
