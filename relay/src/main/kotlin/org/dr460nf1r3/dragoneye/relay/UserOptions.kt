package org.dr460nf1r3.dragoneye.relay

import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import java.nio.file.Path

private const val TOKEN_FILE = "--token-file"
private const val GROUP = "--group"
private const val MATCHER = "--matcher"
private const val MAX_DEVICES = "--max-devices"
private const val NO_GROUPS = "--no-groups"
private const val NO_MATCHERS = "--no-matchers"
private const val DEFAULT = "default"

/** The options of a command, each with all of its values. An error has a message for the operator. */
internal class UserOptions private constructor(
    private val values: Map<String, List<String>>,
) {
    val tokenFile: Path?
        get() = single(TOKEN_FILE)?.let(Path::of)

    val hasLimits: Boolean
        get() = values.keys.any { it in LIMITS }

    /** Null if the options do not name them. */
    val groups: List<String>? = list(name = GROUP, empty = NO_GROUPS)?.distinct()
    private val matchers: List<LabelMatcher>? = matchersOf(list(name = MATCHER, empty = NO_MATCHERS))
    private val maxDevices: String? = single(MAX_DEVICES)?.also(::requireNumber)

    /** Changes only what the options name. */
    fun applyTo(limits: UserLimits): UserLimits =
        UserLimits(
            groups = groups ?: limits.groups,
            matchers = matchers ?: limits.matchers,
            maxDevices = if (maxDevices == null) limits.maxDevices else maxDevices.toIntOrNull(),
        )

    private fun list(
        name: String,
        empty: String,
    ): List<String>? {
        require(name !in values || empty !in values) { "Use $name or $empty, but not both" }
        return values[name] ?: values[empty]
    }

    private fun single(name: String): String? {
        val given = values[name].orEmpty()
        require(given.size <= 1) { "Use $name only one time" }
        return given.firstOrNull()
    }

    companion object {
        val LIMITS: Set<String> = setOf(GROUP, NO_GROUPS, MATCHER, NO_MATCHERS, MAX_DEVICES)
        val TOKEN: Set<String> = setOf(TOKEN_FILE)
        private val WITHOUT_VALUE = setOf(NO_GROUPS, NO_MATCHERS)

        fun parse(
            arguments: List<String>,
            permitted: Set<String>,
        ): UserOptions {
            val values = mutableMapOf<String, List<String>>()
            val rest = arguments.iterator()
            while (rest.hasNext()) {
                val name = rest.next()
                require(name in permitted) { "This command has no option $name\n${UserCommand.USAGE}" }
                val value = if (name in WITHOUT_VALUE) emptyList() else listOf(rest.valueOf(name))
                values[name] = values[name].orEmpty() + value
            }
            return UserOptions(values)
        }

        private fun Iterator<String>.valueOf(name: String): String =
            requireNotNull(if (hasNext()) next().takeUnless { it.startsWith("--") } else null) {
                "The option $name needs a value"
            }

        private fun matcherOf(text: String): LabelMatcher =
            requireNotNull(text.toLabelMatcher()) { "This is not a matcher, for example team=\"db\": $text" }

        private fun matchersOf(texts: List<String>?): List<LabelMatcher>? {
            val matchers = texts?.map(::matcherOf)
            require(matchers == null || matchers.isPermitted()) {
                "A matcher is too long, or there are too many matchers"
            }
            return matchers
        }

        private fun requireNumber(text: String) {
            require(text == DEFAULT || text.toIntOrNull() in 1..DeviceLimits.MOST) {
                "$MAX_DEVICES needs a number from 1 to ${DeviceLimits.MOST}, or $DEFAULT"
            }
        }
    }
}
