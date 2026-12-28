package org.dr460nf1r3.dragoneye.push.work

import android.database.sqlite.SQLiteDatabase
import androidx.work.Configuration
import androidx.work.Data
import androidx.work.WorkManager
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File
import java.time.Clock
import java.util.concurrent.Executors

/** The push services keep the process until the queue returns, so the message must then be in a file. */
@RunWith(RobolectricTestRunner::class)
@Config(application = WorkApplication::class)
class StoredWorkTest {
    private val application = RuntimeEnvironment.getApplication()
    private val executor = Executors.newSingleThreadExecutor()

    @Test
    fun `a new process finds the message as soon as the queue returns`() {
        WorkManager.initialize(application, Configuration.Builder().setTaskExecutor(executor).build())
        executor.execute { Thread.sleep(300) }

        runBlocking { queue().refresh(WITH_RELAY.id, scopeOf("Disk")) }

        val expected = RefreshWorker.inputOf(WITH_RELAY.id, attempts = 5, scopeOf("Disk"))
        assertEquals(listOf(expected), storedInputs())
    }

    private fun queue() = WorkRefreshQueue(WorkManager.getInstance(application), Clock.systemUTC())

    // A connection of its own, as a new process has it.
    private fun storedInputs(): List<Data> {
        val file = File(application.noBackupFilesDir, "androidx.work.workdb")
        return SQLiteDatabase.openDatabase(file, SQLiteDatabase.OpenParams.Builder().build()).use { database ->
            database.rawQuery("SELECT input FROM WorkSpec", null).use { rows ->
                buildList { while (rows.moveToNext()) add(Data.fromByteArray(rows.getBlob(0))) }
            }
        }
    }
}
