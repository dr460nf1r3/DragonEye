package org.dr460nf1r3.dragoneye.relay

import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.alerts.AlertScope
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.isPermitted
import org.dr460nf1r3.dragoneye.core.alerts.limitedTo
import org.dr460nf1r3.dragoneye.core.alerts.toLabelMatcher
import java.nio.file.Path
import kotlin.io.path.readText

/** Which alerts the operator permits for a user. The [groups] come from the configuration of the relay. */
class UserScopes(
    private val groups: Map<String, List<LabelMatcher>> = emptyMap(),
) {
    /**
     * One matching group is enough, and the own list of the user takes away from it. A group that is not in the
     * configuration gives nothing, so a user who has only this one gets no alert.
     */
    fun scopeOf(user: RelayUser): AlertScope {
        val limits = user.limits
        val permitted =
            if (limits.groups.isEmpty()) AlertScope.EVERYTHING else AlertScope(limits.groups.mapNotNull(groups::get))
        return permitted.limitedTo(limits.matchers)
    }

    fun hasAll(names: List<String>): Boolean = groups.keys.containsAll(names)

    companion object {
        private const val FILE = "DRAGONEYE_RELAY_GROUPS_FILE"

        /** Fails with a message for the operator if the [file] is wrong. Without a file there are no groups. */
        fun read(file: Path?): UserScopes = UserScopes(file?.let { parse(it.readText()) }.orEmpty())

        // The error goes into the log, which must not have the name of a group or a matcher.
        private fun parse(text: String): Map<String, List<LabelMatcher>> {
            val file =
                try {
                    Json.decodeFromString<Map<String, List<String>>>(text)
                } catch (_: SerializationException) {
                    throw IllegalArgumentException("$FILE must have an object with lists of matchers")
                }
            return file.entries
                .withIndex()
                .associate { (index, entry) -> entry.key to matchersOf(group = index + 1, texts = entry.value) }
        }

        private fun matchersOf(
            group: Int,
            texts: List<String>,
        ): List<LabelMatcher> {
            val matchers =
                texts.mapIndexed { index, text ->
                    requireNotNull(text.toLabelMatcher()) { "$FILE: matcher ${index + 1} of group $group is not valid" }
                }
            require(matchers.isPermitted()) { "$FILE: the matchers of group $group are too many or too long" }
            return matchers
        }
    }
}
