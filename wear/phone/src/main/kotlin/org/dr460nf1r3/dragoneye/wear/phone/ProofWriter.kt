package org.dr460nf1r3.dragoneye.wear.phone

import android.content.Context
import androidx.core.content.edit
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.dr460nf1r3.dragoneye.core.wear.SyncProof
import java.time.Clock
import javax.inject.Inject
import javax.inject.Singleton

private const val FILE = "wear"
private const val COUNT = "count"

/** Counts in a file, so the number also grows after the end of the process. */
@Singleton
internal class ProofWriter
    @Inject
    constructor(
        @param:ApplicationContext private val context: Context,
        private val dataLayer: PhoneDataLayer,
        private val clock: Clock,
    ) {
        private val mutex = Mutex()

        /** Null if Google Play services did not take the data item. */
        suspend fun write(): SyncProof? =
            mutex.withLock {
                val proof = SyncProof(nextCount(), clock.instant())
                proof.takeIf { dataLayer.put(SyncProof.ITEM_PATH, it.toBytes()) }
            }

        private fun nextCount(): Int {
            val file = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
            val next = file.getInt(COUNT, 0) + 1
            file.edit { putInt(COUNT, next) }
            return next
        }
    }
