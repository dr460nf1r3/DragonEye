package org.dr460nf1r3.dragoneye.lint

import org.dr460nf1r3.dragoneye.lint.AndroidRegexToken.Role

/** Finds what the ICU engine of Android refuses or reads in another way than the JVM. */
internal class AndroidRegexReader(
    private val pattern: String,
) {
    private val corrections = linkedSetOf<String>()
    private val groups = ArrayDeque<Role>()
    private val references = mutableListOf<Int>()
    private var captures = 0
    private var position = 0
    private var isInSet = false
    private var last = Role.ALTERNATIVE

    /** Empty for a pattern that both engines read in the same way. */
    fun corrections(): Set<String> {
        while (position < pattern.length) {
            if (last in STARTS && pattern[position] == '{') corrections += """Escape the brace: \{."""
            val (token, text) = nextToken()
            position += text.length
            token.correction?.let(corrections::add)
            follow(token.role, text)
            last = token.role
        }
        if (references.any { it > captures } && VARIABLE_PART !in pattern) {
            corrections += "Refer to a group that exists."
        }
        return corrections
    }

    private fun nextToken(): Pair<AndroidRegexToken, String> {
        val tokens = if (isInSet) AndroidRegexToken.IN_SET else AndroidRegexToken.OUTSIDE_SET
        return tokens.firstNotNullOf { token -> token.textAt(pattern, position)?.let { token to it } }
    }

    private fun follow(
        role: Role,
        text: String,
    ) {
        when (role) {
            Role.NONE, Role.ALTERNATIVE -> Unit
            Role.SET_START -> isInSet = true
            Role.SET_END -> isInSet = false
            Role.GROUP, Role.LOOK_AHEAD, Role.LOOK_BEHIND -> groups.addLast(role)
            Role.CAPTURE -> startCapture()
            Role.GROUP_END -> endGroup()
            Role.UNLIMITED -> checkLimit()
            Role.BACK_REFERENCE -> references += text.last().digitToInt()
        }
    }

    private fun startCapture() {
        captures++
        groups.addLast(Role.CAPTURE)
    }

    private fun endGroup() {
        val isLook = groups.removeLastOrNull() in LOOKS
        if (isLook && pattern.getOrNull(position) in QUANTIFIERS) {
            corrections += "Remove the quantifier of the position."
        }
    }

    private fun checkLimit() {
        if (Role.LOOK_BEHIND in groups) {
            corrections += "Give the look-behind a limit, for example {0,9} instead of *."
        }
    }

    private companion object {
        val LOOKS = setOf(Role.LOOK_AHEAD, Role.LOOK_BEHIND)

        // The JVM ignores a quantifier with nothing before it.
        val STARTS = LOOKS + setOf(Role.ALTERNATIVE, Role.GROUP, Role.CAPTURE)
        val QUANTIFIERS = setOf('*', '+', '?', '{')
    }
}
