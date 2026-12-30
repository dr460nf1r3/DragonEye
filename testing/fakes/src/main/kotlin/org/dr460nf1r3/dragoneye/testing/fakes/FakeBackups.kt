package org.dr460nf1r3.dragoneye.testing.fakes

import org.dr460nf1r3.dragoneye.core.backup.Backup
import org.dr460nf1r3.dragoneye.core.backup.Backups
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.StackError

/** Gives the [file] for each password, and opens each file as the [backup]. */
class FakeBackups(
    var backup: Backup = SampleBackup(),
    val file: ByteArray = "a backup".toByteArray(),
) : Backups {
    /** A file needs this password while it is not null. */
    var password: String? = null

    /** What each file is instead of the [backup]. */
    var problem: OpenedBackup? = null

    /** A new backup and a restore fail with it while it is not null. */
    var error: StackError? = null

    /** What happens on the phone while the app calculates the key or writes. */
    var beforeAnswer: suspend () -> Unit = {}

    /** The password of each new backup. */
    val created = mutableListOf<String?>()
    val restored = mutableListOf<Backup>()

    /** The password of each attempt to open a file. */
    val opened = mutableListOf<String?>()

    override suspend fun create(password: String?): Outcome<ByteArray> {
        created += password
        beforeAnswer()
        return error.orElse { file }
    }

    override suspend fun open(
        file: ByteArray,
        password: String?,
    ): OpenedBackup {
        opened += password
        beforeAnswer()
        val needed = this.password
        return problem ?: when {
            needed == null || password == needed -> OpenedBackup.Ready(backup)
            password == null -> OpenedBackup.PasswordNeeded
            else -> OpenedBackup.NotDecrypted
        }
    }

    override suspend fun restore(backup: Backup): Outcome<Unit> {
        restored += backup
        beforeAnswer()
        return error.orElse { }
    }
}
