package org.dr460nf1r3.dragoneye.core.diagram.flamegraph

// A name comes from the server, and some of the expressions need much more time for a long text.
private const val LONGEST_NAME = 500
private const val PACKAGE = "package"

private val IMPORT_PATH = Regex("""^(?:[0-9A-Za-z_.-]+/)+(?=.)""")

// From the most specific form of a name to the least specific one.
private val FORMS =
    listOf(
        """^(?<package>([^/]*/)*)(.*\.php+)(.*)$""",
        """^(?<package>([^/]*/)*)(.*\.py+)(.*)$""",
        """^(?<package>([^/]*/)*)(.*\.rb+)(.*)$""",
        """^(\./node_modules/)?(?<package>[^/]*)(.*\.?(jsx?|tsx?)?):(.*):(.*)$""",
        """^(?<package>.*?/.*?\.|.*?\.|.+)(.*)$""",
    ).map(::Regex)

/**
 * The package of a function in the forms of PHP, Python, Ruby, Node.js and Go. Any other name has one of them too.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/colors.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun packageOf(name: String): String {
    val short = name.take(LONGEST_NAME)
    val parts = FORMS.firstNotNullOfOrNull { it.find(short) } ?: return ""
    return parts.groups[PACKAGE]?.value.orEmpty()
}

/**
 * The name without the path of its import.
 * Ported from packages/grafana-flamegraph/src/FlameGraph/rendering.ts of Grafana 13.4.0 (Apache-2.0).
 */
internal fun shortNameOf(name: String): String = name.replace(IMPORT_PATH, "")
