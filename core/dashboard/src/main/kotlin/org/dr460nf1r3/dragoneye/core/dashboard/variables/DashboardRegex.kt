package org.dr460nf1r3.dragoneye.core.dashboard.variables

private const val SLASH = "/"
private val SLASHED = Regex("""/(.*?)/(g?i?m?y?s?)""")

/** A regular expression of a dashboard, which has the form of JavaScript. */
public class DashboardRegex private constructor(
    private val engine: RegexEngine,
    /** Whether a replacement changes each place and not only the first one. */
    public val isGlobal: Boolean,
) {
    public fun finds(text: String): Boolean = engine.findAll(text).any()

    public fun findAll(text: String): Sequence<RegexMatch> = engine.findAll(text)

    public companion object {
        /**
         * Null if [text] is not a regular expression. Without slashes it must match the whole value.
         *
         * Ported from packages/grafana-data/src/text/string.ts of Grafana 13.4.0 (Apache-2.0).
         */
        public fun parse(text: String): DashboardRegex? {
            val slashed = SLASHED.matchEntire(text)?.run { destructured.toList() }
            val (pattern, flags) = slashed ?: listOf("^$text$", "")
            return if (slashed == null && text.startsWith(SLASH)) null else compile(pattern, flags)
        }

        private fun compile(
            pattern: String,
            flags: String,
        ): DashboardRegex? =
            RegexEngine.compile(pattern, optionsOf(flags))?.let { DashboardRegex(it, isGlobal = 'g' in flags) }

        private fun optionsOf(flags: String): Set<RegexOption> =
            buildSet {
                if ('i' in flags) add(RegexOption.IGNORE_CASE)
                if ('m' in flags) add(RegexOption.MULTILINE)
                if ('s' in flags) add(RegexOption.DOT_MATCHES_ALL)
            }
    }
}
