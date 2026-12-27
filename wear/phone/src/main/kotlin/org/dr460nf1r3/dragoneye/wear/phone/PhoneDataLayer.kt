package org.dr460nf1r3.dragoneye.wear.phone

/** The part of the Data Layer that the phone uses. A test has no Google Play services. */
internal interface PhoneDataLayer {
    /** Replaces the data item at the [path]. False if Google Play services did not take it. */
    suspend fun put(
        path: String,
        content: ByteArray,
    ): Boolean
}
