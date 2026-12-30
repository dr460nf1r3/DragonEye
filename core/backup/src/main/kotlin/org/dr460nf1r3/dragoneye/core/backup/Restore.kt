package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/**
 * The order of section 5 of the specification of the backup. The process can end after each write, and [recover] then
 * leads to the state before or after the restore. Only one call may run at a time.
 */
internal class Restore(
    private val parts: BackupParts,
    private val phone: BackedPhone,
    private val journal: RestoreJournal,
    private val newId: () -> String,
) {
    suspend fun run(backup: ReadBackup): Outcome<Unit> =
        phone.profiles.read().then { old ->
            parts.readSettings().then { settings ->
                val next = backup.newProfiles.map { it to it.entry.toProfile(ProfileId(newId())) }
                val record =
                    RestoreRecord(
                        mark = newId(),
                        old = old.profiles.map { it.id },
                        new = next.map { (_, profile) -> profile.id },
                        settings = settings,
                    )
                journal.write(record).then {
                    replace(old = old.profiles, backup = backup, next = next, record = record)
                }
            }
        }

    /** Completes a restore that an earlier process or a full storage stopped, or takes it back. */
    suspend fun recover(): Outcome<Unit> =
        journal.read().then { record ->
            if (record == null) {
                Outcome.Success(Unit)
            } else {
                phone.profiles.lastRestore().then { mark ->
                    if (mark == record.mark) complete(record) else takeBack(record)
                }
            }
        }

    private suspend fun replace(
        old: List<Profile>,
        backup: ReadBackup,
        next: List<Pair<NewProfile, Profile>>,
        record: RestoreRecord,
    ): Outcome<Unit> {
        val profiles = next.map { (_, profile) -> profile }
        val active = profiles.getOrNull(backup.active ?: 0)?.id
        val written =
            next
                .flatMap { (content, profile) -> content.data.map { data -> data to profile } }
                .collect { (data, profile) -> data.writeFor(profile) }
                .then { backup.settings.collect { setting -> setting.write() } }
                .then {
                    phone.relays.leave(old)
                    phone.profiles.replace(ProfileList(profiles, active), record.mark)
                }
        if (written is Outcome.Success) {
            complete(record)
        } else {
            takeBack(record)
            phone.relays.renew()
        }
        return written
    }

    // The app repeats a deletion that fails. The journal stays for it, because the record of a pending end can be
    // lost with the process if the storage is full.
    private suspend fun complete(record: RestoreRecord): Outcome<Unit> =
        if (areGone(record.old)) journal.delete() else Outcome.Success(Unit)

    // A second run must not write the settings again, because the user can change them in between.
    private suspend fun takeBack(record: RestoreRecord): Outcome<Unit> {
        val settings = parts.settings.mapNotNull { part -> record.settings[part.name]?.let(part::decoded) }
        val written = settings.map { it.write() }
        val areGone = areGone(record.new)
        return when {
            written.any { it is Outcome.Failure } -> Outcome.Failure(StackError.StorageFailed)
            areGone -> journal.delete()
            else -> journal.write(record.copy(settings = emptyMap()))
        }
    }

    private suspend fun areGone(profiles: List<ProfileId>): Boolean {
        profiles.forEach { phone.data.end(it, ProfileEnd.DELETED) { Outcome.Success(Unit) } }
        return phone.pending.ends
            .first()
            .none { it.profile in profiles && it.end == ProfileEnd.DELETED }
    }
}
