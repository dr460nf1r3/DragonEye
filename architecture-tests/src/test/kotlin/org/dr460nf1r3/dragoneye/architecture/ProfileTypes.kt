package org.dr460nf1r3.dragoneye.architecture

import com.lemonappdev.konsist.api.declaration.KoClassDeclaration
import com.lemonappdev.konsist.api.declaration.KoPropertyDeclaration

private val CHANGEABLE =
    Regex("""\bvar\b|Mutable(State|Shared)Flow|[mM]utable(Map|List|Set)|ConcurrentHashMap|Atomic""")
private val WORD = Regex("""\w+""")

internal fun words(text: String): Set<String> = WORD.findAll(text).map { it.value }.toSet()

internal fun KoClassDeclaration.memory(): List<KoPropertyDeclaration> =
    if (hasDataModifier) emptyList() else properties().filter { CHANGEABLE.containsMatchIn(it.text) }

private fun KoClassDeclaration.contents(): List<String> =
    if (hasDataModifier) {
        primaryConstructor?.parameters.orEmpty().map { it.type.text }
    } else {
        memory().map { it.text }
    }

/** The names of the types that have a profile, also in one of their own types. */
internal fun typesWithProfile(classes: List<KoClassDeclaration>): Set<String> =
    generateSequence(setOf("Profile", "ProfileId")) { known ->
        val more = classes.filter { type -> type.contents().any { words(it).any(known::contains) } }
        (known + more.map { it.name }).takeIf { it != known }
    }.last()
