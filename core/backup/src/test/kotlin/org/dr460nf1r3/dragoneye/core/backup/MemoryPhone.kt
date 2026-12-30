package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.KSerializer
import kotlinx.serialization.serializer
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock

private val FULL = Outcome.Failure(StackError.StorageFailed)

/** The files of a phone. They survive the process, and [backups] is one process. */
internal class MemoryPhone(
    profiles: List<Profile> = emptyList(),
) {
    var list = ProfileList(profiles, profiles.firstOrNull()?.id)
    var mark: String? = null
    var journal: String? = null
    val settings = mutableMapOf("appearance" to "dark", "app-lock" to "on")
    val sessions = mutableMapOf<ProfileId, String>()
    val queries = mutableMapOf<ProfileId, String>()
    val pending = FakePendingEnds()
    val logger = FakeLogger()

    /** The profiles that left their relay, with what was stored at this moment. */
    val left = mutableListOf<Pair<ProfileId, String?>>()
    var renewals = 0

    /** Runs in the middle of a restore. */
    var onLeave: suspend () -> Unit = {}
    var fault: Fault = Fault.None
    var writes = 0

    /** The Android Keystore does not answer. */
    var isLocked = false
    private var ids = 0

    fun parts() =
        BackupParts(
            settings = settings.keys.mapTo(mutableSetOf(), ::Setting),
            profiles = setOf(OfProfile("sessions", sessions, isLogin = true), OfProfile("queries", queries)),
        )

    fun data() = AllProfileData({ pending }, { setOf(Entries(), OfData(sessions), OfData(queries)) })

    fun backups(work: CoroutineDispatcher = Dispatchers.Unconfined): AppBackups =
        AppBackups(
            parts = parts(),
            phone =
                BackedPhone(
                    profiles = Lists(),
                    journal = Journal(),
                    relays = Relays(),
                    data = data(),
                    pending = pending,
                ),
            stamp = BackupStamp(appVersion = "0.3.0", clock = MovedClock(), newId = { "new-${ids++}" }),
            logger = logger,
            cipher = BackupCipher(rounds = 1),
            work = work,
        )

    /** All that a user can notice, without the IDs. */
    fun visible(): List<Any?> =
        listOf(
            settings.toMap(),
            list.profiles.map { listOf(it.toEntry(), sessions[it.id], queries[it.id]) },
            list.profiles.indexOfFirst { it.id == list.active },
        )

    /** What is left of a profile that is not in the list. */
    fun leftovers(): Set<ProfileId> = sessions.keys + queries.keys - list.profiles.map { it.id }.toSet()

    private fun write(change: () -> Unit): Outcome<Unit> {
        val number = ++writes
        val current = fault
        return when {
            current is Fault.Fails && current.at == number -> {
                FULL
            }

            current is Fault.Full && current.from <= number -> {
                FULL
            }

            current is Fault.Ends && current.at == number -> {
                if (current.isWritten) change()
                throw ProcessEnded()
            }

            else -> {
                Outcome.Success(change())
            }
        }
    }

    private inner class Lists : ProfileListStore {
        override suspend fun read() = Outcome.Success(list)

        override suspend fun replace(
            next: ProfileList,
            restore: String,
        ): Outcome<Unit> =
            write {
                list = next
                mark = restore
            }

        override suspend fun lastRestore() = Outcome.Success(mark)
    }

    private inner class Journal : JournalFile {
        override suspend fun read() = Outcome.Success(journal)

        override suspend fun write(text: String): Outcome<Unit> = this@MemoryPhone.write { journal = text }

        // The deletion of a file needs no free storage.
        override suspend fun delete(): Outcome<Unit> {
            this@MemoryPhone.write { journal = null }
            journal = null
            return Outcome.Success(Unit)
        }
    }

    private inner class Relays : RelayMembership {
        override suspend fun leave(profiles: List<Profile>) {
            left += profiles.map { it.id to sessions[it.id].takeIf { _ -> it in list.profiles } }
            onLeave()
        }

        override fun renew() {
            renewals++
        }
    }

    private inner class Setting(
        override val name: String,
    ) : SettingPart<String> {
        override val format: KSerializer<String> = serializer()

        override fun isValid(content: String): Boolean = content != "invalid"

        override suspend fun read() = Outcome.Success(settings.getValue(name))

        override suspend fun replace(content: String): Outcome<Unit> = write { settings[name] = content }
    }

    private inner class OfProfile(
        override val name: String,
        private val store: MutableMap<ProfileId, String>,
        override val isLogin: Boolean = false,
    ) : ProfilePart<String> {
        override val format: KSerializer<String> = serializer()

        override fun isValid(
            profile: Profile,
            content: String,
        ): Boolean = content != "invalid"

        override suspend fun read(profile: Profile) = if (isLocked) FULL else Outcome.Success(store[profile.id])

        override suspend fun add(
            profile: Profile,
            content: String,
        ): Outcome<Unit> = write { store[profile.id] = content }
    }

    private inner class OfData(
        private val store: MutableMap<ProfileId, String>,
    ) : ProfileData {
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> = write { store -= profile }
    }

    private inner class Entries : ProfileData {
        override suspend fun forget(
            profile: ProfileId,
            end: ProfileEnd,
        ): Outcome<Unit> = write { list = list.copy(profiles = list.profiles.filterNot { it.id == profile }) }
    }
}
