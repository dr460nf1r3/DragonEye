package org.dr460nf1r3.dragoneye.core.model

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class AllProfileDataTest {
    @Test
    fun `a store that fails does not keep the data of the others`() {
        val told = mutableListOf<String>()
        val stores =
            listOf("first", "second", "third").map { name ->
                object : ProfileData {
                    override suspend fun forget(
                        profile: ProfileId,
                        end: ProfileEnd,
                    ) {
                        told += "$name ${profile.value} $end"
                        if (name != "third") throw IOException(name)
                    }
                }
            }

        val failure =
            runBlocking {
                try {
                    AllProfileData { stores.toSet() }.forget(ProfileId("home"), ProfileEnd.MOVED)
                    null
                } catch (exception: IOException) {
                    exception.message
                }
            }

        assertEquals(listOf("first home MOVED", "second home MOVED", "third home MOVED"), told)
        assertEquals("first", failure)
    }
}
