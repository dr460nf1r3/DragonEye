package org.dr460nf1r3.dragoneye.core.device.sealed

import android.util.AtomicFile
import java.io.IOException

/** Keeps the old content if the app ends or the storage is full during the write. */
internal fun AtomicFile.replaceContent(content: ByteArray) {
    val stream = startWrite()
    try {
        stream.write(content)
        finishWrite(stream)
    } catch (exception: IOException) {
        failWrite(stream)
        throw exception
    }
}
