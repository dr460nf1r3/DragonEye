package org.dr460nf1r3.dragoneye.core.backup

import java.security.GeneralSecurityException
import java.security.SecureRandom
import java.text.Normalizer
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

private const val USUAL_ROUNDS = 600_000

// A file with more rounds could stop the app for minutes.
private const val MOST_ROUNDS = 10_000_000

private const val SALT_BYTES = 16
private const val NONCE_BYTES = 12
private const val KEY_BITS = 256
private const val TAG_BITS = 128

/** AES-256-GCM with a key from a password. A test can use fewer [rounds], because each key needs a moment. */
internal class BackupCipher(
    private val rounds: Int = USUAL_ROUNDS,
) {
    private val random = SecureRandom()

    fun seal(
        text: String,
        password: String,
    ): BackupFile {
        val recipe = KeyRecipe(salt = randomBytes(SALT_BYTES).encoded(), rounds = rounds)
        val nonce = randomBytes(NONCE_BYTES)
        val sealed = SealedText(nonce = nonce.encoded(), content = "")
        val content = cipher(recipe, sealed, password).doFinal(text.encodeToByteArray())
        return BackupFile(key = recipe, sealed = sealed.copy(content = content.encoded()))
    }

    /** Null if the password is wrong or somebody changed the file. Ask [isUsable] before. */
    fun open(
        recipe: KeyRecipe,
        sealed: SealedText,
        password: String,
    ): String? =
        try {
            cipher(recipe = recipe, sealed = sealed, password = password, isOpening = true)
                .doFinal(sealed.content.decoded())
                .decodeToString()
        } catch (_: GeneralSecurityException) {
            null
        }

    // Two keyboards can give two forms of the same letter.
    private fun cipher(
        recipe: KeyRecipe,
        sealed: SealedText,
        password: String,
        isOpening: Boolean = false,
    ): Cipher {
        val mode = if (isOpening) Cipher.DECRYPT_MODE else Cipher.ENCRYPT_MODE
        val letters = Normalizer.normalize(password, Normalizer.Form.NFC).toCharArray()
        val source = PBEKeySpec(letters, recipe.salt.decoded(), recipe.rounds, KEY_BITS)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(source).encoded
        source.clearPassword()
        letters.fill(' ')
        return Cipher.getInstance("AES/GCM/NoPadding").apply {
            init(mode, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, sealed.nonce.decoded()))
            updateAAD("$FORMAT\n${recipe.salt}\n${recipe.rounds}".encodeToByteArray())
        }
    }

    private fun randomBytes(size: Int): ByteArray = ByteArray(size).also(random::nextBytes)
}

/** False if the app cannot calculate a key for the file, or if this would take too long. */
internal fun isUsable(
    recipe: KeyRecipe,
    sealed: SealedText,
): Boolean =
    recipe.rounds in 1..MOST_ROUNDS &&
        recipe.salt.sizeOrNull() == SALT_BYTES &&
        sealed.nonce.sizeOrNull() == NONCE_BYTES &&
        sealed.content.sizeOrNull() != null

private fun ByteArray.encoded(): String = Base64.getEncoder().encodeToString(this)

private fun String.decoded(): ByteArray = Base64.getDecoder().decode(this)

private fun String.sizeOrNull(): Int? =
    try {
        decoded().size
    } catch (_: IllegalArgumentException) {
        null
    }
