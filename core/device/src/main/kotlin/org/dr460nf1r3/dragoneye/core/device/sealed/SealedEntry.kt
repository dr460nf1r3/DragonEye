package org.dr460nf1r3.dragoneye.core.device.sealed

import android.util.AtomicFile
import com.google.crypto.tink.Aead
import kotlinx.serialization.json.Json
import org.dr460nf1r3.dragoneye.core.kept.KeptHeader
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.InputStream
import java.nio.ByteBuffer
import java.security.GeneralSecurityException
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

private const val LARGEST_HEADER = 64 * 1024

/**
 * One kept entry in a [file]: the length of the encrypted header, the encrypted header, and the encrypted content. The
 * [place] is a part of the encryption of the header, and the encrypted header is a part of the encryption of the
 * content. No part is thus valid in another file.
 *
 * A damaged file gives a `GeneralSecurityException`.
 */
internal class SealedEntry(
    private val file: File,
    private val place: ByteArray,
    private val key: Aead,
) {
    fun write(
        header: KeptHeader,
        content: String,
    ) {
        val sealedHeader = key.encrypt(Json.encodeToString(header).encodeToByteArray(), place)
        val sealedContent = key.encrypt(zipped(content), sealedHeader)
        val whole = ByteBuffer.allocate(Int.SIZE_BYTES + sealedHeader.size + sealedContent.size)
        whole.putInt(sealedHeader.size).put(sealedHeader).put(sealedContent)
        AtomicFile(file).replaceContent(whole.array())
    }

    /** Does not read the content, because a list only needs the header. */
    fun header(): KeptHeader = AtomicFile(file).openRead().use { headerOf(it.sealedHeader()) }

    /** The content is only decrypted if [isWanted] accepts the header. */
    fun read(isWanted: (KeptHeader) -> Boolean): Pair<KeptHeader, String>? =
        AtomicFile(file).openRead().use { stream ->
            val sealedHeader = stream.sealedHeader()
            val header = headerOf(sealedHeader)
            if (isWanted(header)) header to unzipped(key.decrypt(stream.readBytes(), sealedHeader)) else null
        }

    private fun headerOf(sealedHeader: ByteArray): KeptHeader =
        Json.decodeFromString(key.decrypt(sealedHeader, place).decodeToString())

    private fun InputStream.sealedHeader(): ByteArray {
        val length = readNBytes(Int.SIZE_BYTES).takeIf { it.size == Int.SIZE_BYTES }?.let { ByteBuffer.wrap(it).int }
        if (length == null || length !in 1..LARGEST_HEADER) throw GeneralSecurityException("The entry is damaged")
        return readNBytes(length)
    }

    private fun zipped(text: String): ByteArray {
        val bytes = ByteArrayOutputStream()
        GZIPOutputStream(bytes).use { it.write(text.encodeToByteArray()) }
        return bytes.toByteArray()
    }

    private fun unzipped(content: ByteArray): String =
        GZIPInputStream(content.inputStream()).use { it.readBytes().decodeToString() }
}
