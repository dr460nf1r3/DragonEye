package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import org.junit.Test

class ViewModelTest {
    private val viewModels = productionFiles.flatMap { it.classes() }.filter { it.name.endsWith("ViewModel") }

    @Test
    fun `a view model holds no context, view or composable`() {
        viewModels.assertNone("Expose state and read the context or draw in the composable") {
            it.heldTypes().any(UI_TYPE::containsMatchIn)
        }
    }

    private fun KoClassDeclaration.heldTypes(): List<String> =
        primaryConstructor
            ?.parameters
            .orEmpty()
            .map { it.type.text } + properties().mapNotNull { it.type?.text }

    private companion object {
        val UI_TYPE = Regex("""\b(Context|Activity|Application|View|ComposeView|Composable)\b""")
    }
}
