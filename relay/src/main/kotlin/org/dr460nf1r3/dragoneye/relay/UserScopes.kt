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
        /** Fails with a message for the operator if the [file] is wrong. Without a file there are no groups. */
        fun read(file: Path?): UserScopes = UserScopes(file?.let { parse(it.readText()) }.orEmpty())

        private fun parse(text: String): Map<String, List<LabelMatcher>> =
            try {
                Json.decodeFromString<Map<String, List<String>>>(text)
            } catch (_: SerializationException) {
                throw IllegalArgumentException("DRAGONEYE_RELAY_GROUPS_FILE must have an object with lists of matchers")
            }.mapValues { (group, list) -> list.map { matcherOf(group, it) }.also { requirePermitted(group, it) } }

        private fun matcherOf(
            group: String,
            text: String,
        ): LabelMatcher =
            requireNotNull(text.toLabelMatcher()) {
                "DRAGONEYE_RELAY_GROUPS_FILE has a matcher that is not valid in the group $group: $text"
            }

        private fun requirePermitted(
            group: String,
            matchers: List<LabelMatcher>,
        ) {
            require(matchers.isPermitted()) {
                "DRAGONEYE_RELAY_GROUPS_FILE has too many or too long matchers in the group $group"
            }
        }
    }
}
