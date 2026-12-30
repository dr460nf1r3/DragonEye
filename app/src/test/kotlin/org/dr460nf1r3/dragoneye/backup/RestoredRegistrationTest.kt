package org.dr460nf1r3.dragoneye.backup

import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.dr460nf1r3.dragoneye.core.backup.AppBackups
import org.dr460nf1r3.dragoneye.core.backup.BackedPhone
import org.dr460nf1r3.dragoneye.core.backup.BackupParts
import org.dr460nf1r3.dragoneye.core.backup.BackupStamp
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.backup.OpenedBackup
import org.dr460nf1r3.dragoneye.core.backup.ProfileList
import org.dr460nf1r3.dragoneye.core.backup.ProfileListStore
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.StackError
import org.dr460nf1r3.dragoneye.push.HOME
import org.dr460nf1r3.dragoneye.push.PushBench
import org.dr460nf1r3.dragoneye.push.RelayExit
import org.dr460nf1r3.dragoneye.testing.fakes.FakeLogger
import org.dr460nf1r3.dragoneye.testing.fakes.FakePendingEnds
import org.dr460nf1r3.dragoneye.testing.fakes.MovedClock
import org.dr460nf1r3.dragoneye.testing.fakes.expectSuccess
import org.dr460nf1r3.dragoneye.testing.fakes.profileDataOf
import org.junit.Assert.assertEquals
import org.junit.Test

private val NEW = ProfileId("new")

/** What a restore does at the relay and at the push service. */
@OptIn(ExperimentalCoroutinesApi::class)
class RestoredRegistrationTest {
    private var isFull = false

    @Test
    fun `the old profile leaves the relay, and the new one registers`() =
        restored { bench, result ->
            assertEquals(Outcome.Success(Unit), result)
            assertEquals("the profile was gone before it left", 1, bench.relay.removed.size)
            assertEquals(setOf(NEW), bench.transport.registered.keys)
        }

    @Test
    fun `a restore that fails registers the old profile again`() {
        isFull = true
        restored { bench, result ->
            assertEquals(Outcome.Failure(StackError.StorageFailed), result)
            assertEquals(1, bench.relay.removed.size)
            assertEquals(setOf(HOME.id), bench.transport.registered.keys)
            assertEquals("the registration has no device", true, bench.device() != null)
        }
    }

    private fun restored(check: suspend TestScope.(PushBench, Outcome<Unit>) -> Unit) =
        runTest {
            val bench = PushBench(backgroundScope)
            bench.sync.start()
            runCurrent()
            assertEquals(setOf(HOME.id), bench.transport.registered.keys)
            val backups = backupsOf(bench, StandardTestDispatcher(testScheduler))
            val opened = backups.open(backups.create(password = null).expectSuccess(), password = null)

            val result = backups.restore((opened as OpenedBackup.Ready).backup)
            runCurrent()

            check(bench, result)
        }

    private fun TestScope.backupsOf(
        bench: PushBench,
        work: CoroutineDispatcher,
    ): AppBackups {
        val pending = FakePendingEnds()
        val ids = generateSequence(0) { it + 1 }.map { if (it == 0) NEW.value else "mark" }.iterator()
        return AppBackups(
            parts = BackupParts(emptySet(), emptySet()),
            phone =
                BackedPhone(
                    profiles = Lists(bench),
                    journal = Journal(),
                    relays = relaysOf(bench),
                    data = profileDataOf(pending) { emptySet() },
                    pending = pending,
                ),
            stamp = BackupStamp("0.3.0", MovedClock(), ids::next),
            logger = FakeLogger(),
            work = work,
        )
    }

    private fun TestScope.relaysOf(bench: PushBench): RelaysOfPhone {
        val exit = RelayExit(bench.registrar, backgroundScope)
        return RelaysOfPhone({ exit }, { bench.sync })
    }

    private inner class Lists(
        private val bench: PushBench,
    ) : ProfileListStore {
        private var mark: String? = null

        override suspend fun read() =
            Outcome.Success(
                ProfileList(
                    bench.profiles.profiles.first(),
                    bench.profiles.active
                        .first()
                        ?.id,
                ),
            )

        override suspend fun replace(
            next: ProfileList,
            restore: String,
        ): Outcome<Unit> {
            if (isFull) return Outcome.Failure(StackError.StorageFailed)
            bench.profiles.profiles
                .first()
                .forEach { bench.profiles.delete(it.id) }
            next.profiles.forEach { bench.profiles.save(it).expectSuccess() }
            mark = restore
            return Outcome.Success(Unit)
        }

        override suspend fun lastRestore() = Outcome.Success(mark)
    }

    private class Journal : JournalFile {
        private var text: String? = null

        override suspend fun read() = Outcome.Success(text)

        override suspend fun write(text: String): Outcome<Unit> {
            this.text = text
            return Outcome.Success(Unit)
        }

        override suspend fun delete(): Outcome<Unit> {
            text = null
            return Outcome.Success(Unit)
        }
    }
}
