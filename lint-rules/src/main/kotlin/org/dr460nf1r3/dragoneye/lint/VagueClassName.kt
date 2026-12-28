package org.dr460nf1r3.dragoneye.lint

import dev.detekt.api.Config
import dev.detekt.api.Entity
import dev.detekt.api.Finding
import dev.detekt.api.Rule
import org.jetbrains.kotlin.psi.KtClassOrObject

class VagueClassName(
    config: Config,
) : Rule(config, "A vague class name attracts code that does not belong together.") {
    override fun visitClassOrObject(classOrObject: KtClassOrObject) {
        super.visitClassOrObject(classOrObject)
        val name = classOrObject.name.orEmpty()
        if (VAGUE_SUFFIXES.any(name::endsWith)) {
            report(Finding(Entity.atName(classOrObject), "$name is a vague name. Name the responsibility instead."))
        }
    }

    private companion object {
        val VAGUE_SUFFIXES = listOf("Util", "Utils", "Helper", "Helpers", "Manager")
    }
}
