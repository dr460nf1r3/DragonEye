package org.dr460nf1r3.dragoneye.core.alerts

import com.google.re2j.Pattern
import com.google.re2j.PatternSyntaxException
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The matcher of Alertmanager for one label. The app and the relay both use it, so they find the same alerts. */
@Serializable
public data class LabelMatcher(
    val name: String,
    val value: String,
    val operation: Operation = Operation.EQUALS,
) {
    /** This library has the syntax of Alertmanager. A regular expression of Java accepts more, and can take minutes. */
    internal val pattern: Pattern? by lazy {
        try {
            Pattern.compile(value)
        } catch (_: PatternSyntaxException) {
            null
        }
    }

    /** False if Alertmanager refuses the name or cannot read the value as a regular expression. */
    val isValid: Boolean
        get() =
            name.isNotEmpty() &&
                when (operation) {
                    Operation.EQUALS, Operation.NOT_EQUALS -> true
                    Operation.MATCHES, Operation.NOT_MATCHES -> pattern != null
                }

    /** The notation of Alertmanager and PromQL. */
    override fun toString(): String {
        val escaped =
            value
                .replace(oldValue = "\\", newValue = "\\\\")
                .replace(oldValue = "\"", newValue = "\\\"")
                .replace(oldValue = "\n", newValue = "\\n")
        return "$name${operation.symbol}\"$escaped\""
    }

    @Serializable
    public enum class Operation(
        public val symbol: String,
    ) {
        @SerialName("=")
        EQUALS("="),

        @SerialName("!=")
        NOT_EQUALS("!="),

        /** The regular expression must match the whole value. */
        @SerialName("=~")
        MATCHES("=~"),

        @SerialName("!~")
        NOT_MATCHES("!~"),
    }
}

/** A missing label counts as an empty value. A matcher that is not valid matches nothing. */
public fun LabelMatcher.matches(labels: Map<String, String>): Boolean {
    val label = labels[name].orEmpty()
    return when (operation) {
        LabelMatcher.Operation.EQUALS -> label == value
        LabelMatcher.Operation.NOT_EQUALS -> label != value
        LabelMatcher.Operation.MATCHES -> pattern?.matches(label) == true
        LabelMatcher.Operation.NOT_MATCHES -> pattern?.matches(label) == false
    }
}
