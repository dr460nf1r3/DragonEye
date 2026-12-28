package org.dr460nf1r3.dragoneye.core.device.sealed

import android.security.KeyStoreException
import android.util.AtomicFile
import com.google.crypto.tink.Aead
import com.google.crypto.tink.Configuration
import com.google.crypto.tink.KeysetHandle
import com.google.crypto.tink.TinkProtoKeysetFormat
import com.google.crypto.tink.aead.AeadConfig2026
import com.google.crypto.tink.aead.PredefinedAeadParameters
import org.dr460nf1r3.dragoneye.core.model.Logger
import java.io.File
import java.io.IOException
import java.security.GeneralSecurityException
import java.security.ProviderException

/**
 * The key for the files of the app, encrypted with the [masterKey]. The app asks the slow Android Keystore only once.
 *
 * A new key set replaces only one that the master key cannot decrypt, and the user signs in again. Each other fault is
 * an `IOException`, because a new key set would delete the logins without a need. A Keystore that does not know the
 * master key is such a fault too, because it can give this answer although the key exists.
 */
internal class KeySetFile(
    private val file: File,
    private val masterKey: MasterKey,
    private val logger: Logger,
) : Aead {
    private val key by lazy { load() }

    override fun encrypt(
        plaintext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray = key.encrypt(plaintext, associatedData)

    override fun decrypt(
        ciphertext: ByteArray,
        associatedData: ByteArray?,
    ): ByteArray = key.decrypt(ciphertext, associatedData)

    private fun load(): Aead {
        val keySet =
            try {
                read() ?: create()
            } catch (exception: ProviderException) {
                throw IOException("The Android Keystore does not answer", exception)
            }
        return keySet.getPrimitive(ALGORITHMS, Aead::class.java)
    }

    private fun read(): KeysetHandle? {
        if (!file.exists()) return null
        val master =
            findMaster() ?: findMaster() ?: throw IOException("The Android Keystore does not know the master key")
        return try {
            decryptWith(master)
        } catch (exception: GeneralSecurityException) {
            if (exception.isTransient()) throw IOException("The Android Keystore is not ready", exception)
            logger.warn("The key of the encrypted files is lost, so the user must sign in again", exception)
            null
        }
    }

    private fun findMaster(): Aead? =
        try {
            masterKey.find()
        } catch (exception: GeneralSecurityException) {
            throw IOException("The Android Keystore does not give the master key", exception)
        }

    private fun decryptWith(master: Aead): KeysetHandle =
        TinkProtoKeysetFormat.parseEncryptedKeyset(
            AtomicFile(file).readFully(),
            master,
            PURPOSE,
            ALGORITHMS,
        )

    private fun create(): KeysetHandle =
        try {
            val keySet = KeysetHandle.generateNew(PredefinedAeadParameters.AES256_GCM, ALGORITHMS)
            val master = masterKey.create()
            val encrypted = TinkProtoKeysetFormat.serializeEncryptedKeyset(keySet, master, PURPOSE, ALGORITHMS)
            AtomicFile(file).replaceContent(encrypted)
            keySet
        } catch (exception: GeneralSecurityException) {
            throw IOException("The Android Keystore makes no key, or the key does not work", exception)
        }

    private fun GeneralSecurityException.isTransient(): Boolean =
        generateSequence<Throwable>(this) { it.cause }.any { it is KeyStoreException && it.isTransientFailure }

    private companion object {
        val ALGORITHMS: Configuration = AeadConfig2026.get()
        val PURPOSE = "dragoneye key set".toByteArray()
    }
}
