package org.dr460nf1r3.dragoneye.feature.settings.backup

sealed interface FileContent {
    class Bytes(
        val bytes: ByteArray,
    ) : FileContent {
        fun isEmpty(): Boolean = bytes.isEmpty()
    }

    /** No backup has this size, and the memory of a phone has no place for each file. */
    data object TooLarge : FileContent

    data object NotReadable : FileContent
}
