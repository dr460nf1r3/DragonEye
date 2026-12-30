package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.then

/** The parts of all stores. No two of one kind have the same name. */
public class BackupParts(
    internal val settings: Set<SettingPart<*>>,
    internal val profiles: Set<ProfilePart<*>>,
) {
    /** By the name of the part. */
    internal suspend fun readSettings(): Outcome<Map<String, JsonElement>> =
        settings
            .collect { part -> part.encoded().then { Outcome.Success(part.name to it) } }
            .then { Outcome.Success(it.toMap()) }

    /** By the name of the part, without the stores that have nothing for the [profile]. */
    internal suspend fun readOf(profile: Profile): Outcome<Map<String, JsonElement>> =
        profiles
            .collect { part -> part.encoded(profile).then { Outcome.Success(part.name to it) } }
            .then { all -> Outcome.Success(all.mapNotNull { (name, content) -> content?.let { name to it } }.toMap()) }
}

private suspend fun <T : Any> SettingPart<T>.encoded(): Outcome<JsonElement> =
    read().then { Outcome.Success(CONTENT_JSON.encodeToJsonElement(format, it)) }

private suspend fun <T : Any> ProfilePart<T>.encoded(profile: Profile): Outcome<JsonElement?> =
    read(profile).then { content ->
        Outcome.Success(content?.let { CONTENT_JSON.encodeToJsonElement(format, it) })
    }

/** Stops at the first failure. */
internal suspend fun <T, R> Iterable<T>.collect(next: suspend (T) -> Outcome<R>): Outcome<List<R>> {
    val results = mutableListOf<R>()
    for (item in this) {
        when (val result = next(item)) {
            is Outcome.Success -> results += result.value
            is Outcome.Failure -> return result
        }
    }
    return Outcome.Success(results)
}
