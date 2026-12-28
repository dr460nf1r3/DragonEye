package org.dr460nf1r3.dragoneye.testing.fakes

import androidx.datastore.core.Serializer
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.InputStream
import java.io.OutputStream

/** A fake that breaks the contract of a store makes the tests of its users prove nothing. */
class FakeSealedStorageTest {
    private val storage = FakeSealedStorage()

    @Test
    fun `opens the same store for the same name`() =
        runTest {
            storage.open("counter", Counter).updateData { 5 }

            assertEquals(5, storage.open("counter", Counter).data.first())
            assertEquals(0, storage.open("other", Counter).data.first())
        }

    @Test
    fun `loses no concurrent update`() =
        runTest {
            val store = storage.open("counter", Counter)

            repeat(10) {
                launch {
                    store.updateData { value ->
                        yield()
                        value + 1
                    }
                }
            }
            testScheduler.advanceUntilIdle()

            assertEquals(10, store.data.first())
        }

    private object Counter : Serializer<Int> {
        override val defaultValue = 0

        override suspend fun readFrom(input: InputStream): Int = input.read()

        override suspend fun writeTo(
            t: Int,
            output: OutputStream,
        ) {
            output.write(t)
        }
    }
}
