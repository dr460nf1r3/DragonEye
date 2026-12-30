package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.serialization.json.JsonElement
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import java.time.Instant

// Each restore gives new IDs, so the check of a file only needs a place for one.
private val NO_ID = ProfileId("")

/** A file whose parts are all decoded and checked. It is no data class, because it has the logins. */
internal class ReadBackup(
    override val createdAt: Instant,
    override val appVersion: String,
    val settings: List<NewSetting>,
    val newProfiles: List<NewProfile>,
    /** The place in the [newProfiles]. */
    val active: Int?,
) : Backup {
    override val profiles: List<Backup.Entry> =
        newProfiles.map { Backup.Entry(name = it.entry.name, hasLogin = it.data.any(NewData<*>::isLogin)) }
}

/** Null if a part of the content is not what the app would write. A part that the app does not know is ignored. */
internal fun BackupContent.checkedBy(parts: BackupParts): ReadBackup? {
    val settings = parts.settings.decodeAll(settings, { it.name }) { part, content -> part.decoded(content) }
    val profiles = profiles.map { it.checkedBy(parts) }.withoutGaps()
    val isValid = settings?.all { it.isValid } == true && (active == null || active in this.profiles.indices)
    return if (isValid && profiles != null) {
        ReadBackup(
            createdAt = createdAt,
            appVersion = version,
            settings = settings,
            newProfiles = profiles,
            active = active,
        )
    } else {
        null
    }
}

private fun ProfileContent.checkedBy(all: BackupParts): NewProfile? {
    val data = all.profiles.decodeAll(parts, { it.name }) { part, content -> part.decoded(content) }
    val wanted = profile.toProfile(NO_ID)
    return data
        ?.takeIf { profile.isValid() && it.all { content -> content.isValidFor(wanted) } }
        ?.let { NewProfile(profile, it) }
}

/** Null if one of the [contents] cannot be decoded. */
internal fun <P, R : Any> Set<P>.decodeAll(
    contents: Map<String, JsonElement>,
    nameOf: (P) -> String,
    decode: (P, JsonElement) -> R?,
): List<R>? =
    mapNotNull { part -> contents[nameOf(part)]?.let { part to it } }
        .map { (part, content) -> decode(part, content) }
        .withoutGaps()

private fun <T : Any> List<T?>.withoutGaps(): List<T>? = filterNotNull().takeIf { it.size == size }
