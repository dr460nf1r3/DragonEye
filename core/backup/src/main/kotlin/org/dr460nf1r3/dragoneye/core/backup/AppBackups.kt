package org.dr460nf1r3.dragoneye.core.backup

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.core.model.then

/** Create one for each app, because two restores at the same time would mix their data. */
public class AppBackups internal constructor(
    private val parts: BackupParts,
    private val phone: BackedPhone,
    private val stamp: BackupStamp,
    logger: Logger,
    cipher: BackupCipher,
    private val work: CoroutineDispatcher,
) : Backups {
    private val turn = Mutex()
    private val format = BackupFormat(parts, cipher)
    private val restore =
        Restore(
            parts = parts,
            phone = phone,
            journal = RestoreJournal(phone.journal, logger),
            newId = stamp.newId,
        )

    /** Uses the [work] for the key, because its calculation takes about a second. */
    public constructor(
        parts: BackupParts,
        phone: BackedPhone,
        stamp: BackupStamp,
        logger: Logger,
        work: CoroutineDispatcher = Dispatchers.Default,
    ) : this(
        parts = parts,
        phone = phone,
        stamp = stamp,
        logger = logger,
        cipher = BackupCipher(),
        work = work,
    )

    // A backup that nobody can restore is worse than none, and only this moment can still tell the user.
    override suspend fun create(password: String?): Outcome<ByteArray> =
        withContext(work) {
            settled { content() }.then { content ->
                format.write(content, password)?.let { Outcome.Success(it) } ?: UNUSABLE
            }
        }

    override suspend fun open(
        file: ByteArray,
        password: String?,
    ): OpenedBackup = withContext(work) { format.read(file, password) }

    override suspend fun restore(backup: Backup): Outcome<Unit> =
        if (backup is ReadBackup) {
            withContext(NonCancellable + work) { settled { restore.run(backup) } }
        } else {
            Outcome.Failure(StackError.Malformed("Only open gives a backup that the app can restore"))
        }

    /** Call it at each start of the process, before something works with the profiles. */
    public suspend fun recover(): Outcome<Unit> = settled { Outcome.Success(Unit) }

    // A new journal would lose the settings of a restore that is not taken back yet.
    private suspend fun <T> settled(next: suspend () -> Outcome<T>): Outcome<T> =
        turn.withLock { withContext(NonCancellable + work) { restore.recover() }.then { next() } }

    private suspend fun content(): Outcome<BackupContent> =
        phone.profiles.read().then { all ->
            parts.readSettings().then { settings ->
                all.profiles.collect(::contentOf).then { profiles ->
                    Outcome.Success(
                        BackupContent(
                            version = stamp.appVersion,
                            createdAt = stamp.clock.instant(),
                            settings = settings,
                            profiles = profiles,
                            active = all.profiles.indexOfFirst { it.id == all.active }.takeIf { it >= 0 },
                        ),
                    )
                }
            }
        }

    private suspend fun contentOf(profile: Profile): Outcome<ProfileContent> =
        parts.readOf(profile).then { Outcome.Success(ProfileContent(profile.toEntry(), it)) }

    private companion object {
        val UNUSABLE = Outcome.Failure(StackError.Malformed("The app could not read this backup again"))
    }
}
