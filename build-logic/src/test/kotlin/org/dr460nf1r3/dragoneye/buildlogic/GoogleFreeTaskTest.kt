package org.dr460nf1r3.dragoneye.buildlogic

import org.junit.Assert.assertEquals
import org.junit.Test

class GoogleFreeTaskTest {
    @Test
    fun `finds the libraries of Firebase and Play services`() {
        val proprietary =
            listOf(
                "com.google.android.datatransport:transport-runtime:3.3.0",
                "com.google.android.gms:play-services-base:18.5.0",
                "com.google.firebase:firebase-messaging:26.0.3",
            )
        val free = listOf("com.google.dagger:hilt-android:2.61", "com.google.crypto.tink:tink-android:1.24.0")

        assertEquals(proprietary, proprietaryIn((free + proprietary).toSet()))
    }
}
