package org.dr460nf1r3.dragoneye.core.backup

/** Several forms of the whole file are in memory at the same time, and a phone gives an app 256 MB. */
public const val LARGEST_FILE: Int = 16 * 1024 * 1024

/** Section 3 of the specification of the backup. */
internal class BackupFormat(
    private val parts: BackupParts,
    private val cipher: BackupCipher,
) {
    /** Null if the app could not read the file again. */
    fun write(
        content: BackupContent,
        password: String?,
    ): ByteArray? {
        if (content.checkedBy(parts) == null) return null
        val file =
            if (password == null) {
                val element = CONTENT_JSON.encodeToJsonElement(BackupContent.serializer(), content)
                BackupFile(content = element)
            } else {
                cipher.seal(CONTENT_JSON.encodeToString(BackupContent.serializer(), content), password)
            }
        return FILE_JSON
            .encodeToString(BackupFile.serializer(), file)
            .encodeToByteArray()
            .takeIf { it.size <= LARGEST_FILE }
    }

    fun read(
        file: ByteArray,
        password: String?,
    ): OpenedBackup {
        val text = if (file.size > LARGEST_FILE) "" else file.decodeToString()
        val version = FILE_JSON.read(BackupHeader.serializer(), text)?.version
        return when {
            version == null || version < FORMAT -> OpenedBackup.Unreadable
            version > FORMAT -> OpenedBackup.TooNew
            else -> FILE_JSON.read(BackupFile.serializer(), text)?.opened(password) ?: OpenedBackup.Unreadable
        }
    }

    // A file with both forms is from nobody who used this app.
    private fun BackupFile.opened(password: String?): OpenedBackup? =
        when {
            content == null && key != null && sealed != null -> sealed.opened(key, password)
            content != null && key == null && sealed == null -> CONTENT_JSON.read(FORMAT_OF_CONTENT, content).checked()
            else -> null
        }

    private fun SealedText.opened(
        recipe: KeyRecipe,
        password: String?,
    ): OpenedBackup? =
        when {
            !isUsable(recipe, sealed = this) -> null
            password == null -> OpenedBackup.PasswordNeeded
            else -> decrypted(recipe, password)
        }

    private fun SealedText.decrypted(
        recipe: KeyRecipe,
        password: String,
    ): OpenedBackup? {
        val text = cipher.open(recipe, sealed = this, password) ?: return OpenedBackup.NotDecrypted
        return CONTENT_JSON.read(FORMAT_OF_CONTENT, text).checked()
    }

    private fun BackupContent?.checked(): OpenedBackup? = this?.checkedBy(parts)?.let { OpenedBackup.Ready(it) }

    private companion object {
        val FORMAT_OF_CONTENT = BackupContent.serializer()
    }
}
