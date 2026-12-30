package org.dr460nf1r3.dragoneye.feature.settings.backup

import android.content.ContentProvider
import android.content.ContentValues
import android.content.pm.ProviderInfo
import android.database.Cursor
import android.net.Uri
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.provider.DocumentsContract
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import java.io.File
import java.io.FileNotFoundException

private const val AUTHORITY = "org.example.files"
private const val LIMIT = 16 * 1024 * 1024

@RunWith(RobolectricTestRunner::class)
class ResolverBackupFilesTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val address = DocumentsContract.buildDocumentUri(AUTHORITY, "backup").toString()
    private val files = ResolverBackupFiles(RuntimeEnvironment.getApplication().contentResolver)
    private lateinit var provider: Provider

    @Before
    fun install() {
        provider =
            Robolectric
                .buildContentProvider(Provider::class.java)
                .create(ProviderInfo().apply { authority = AUTHORITY })
                .get()
        provider.file = folder.newFile()
    }

    /** Without the truncating mode, the rest of an older and larger file stays behind the backup. */
    @Test
    fun `a backup replaces an older and larger file`() =
        runTest {
            provider.file.writeBytes(ByteArray(100) { 7 })

            assertTrue(files.write(address, byteArrayOf(1, 2, 3)))

            assertArrayEquals(byteArrayOf(1, 2, 3), provider.file.readBytes())
            assertArrayEquals(byteArrayOf(1, 2, 3), (files.read(address) as FileContent.Bytes).bytes)
        }

    @Test
    fun `a file above the limit is not read`() =
        runTest {
            provider.file.writeBytes(ByteArray(LIMIT))
            assertEquals(LIMIT, (files.read(address) as FileContent.Bytes).bytes.size)

            provider.file.appendBytes(byteArrayOf(1))
            assertEquals(FileContent.TooLarge, files.read(address))
        }

    @Test
    fun `an app that does not give the file ends no process`() =
        runTest {
            listOf(FileNotFoundException(), SecurityException(), IllegalArgumentException()).forEach { failure ->
                provider.failure = failure

                assertEquals(FileContent.NotReadable, files.read(address))
                assertFalse(files.write(address, byteArrayOf(1)))
                assertFalse(files.delete(address))
            }
        }

    @Test
    fun `an incomplete file goes away`() =
        runTest {
            assertTrue(files.delete(address))

            assertFalse(provider.file.exists())
        }

    /** Stands for the app that has the files, which is another process on a phone. */
    class Provider : ContentProvider() {
        lateinit var file: File
        var failure: Exception? = null

        override fun openFile(
            uri: Uri,
            mode: String,
        ): ParcelFileDescriptor {
            failure?.let { throw it }
            return ParcelFileDescriptor.open(file, ParcelFileDescriptor.parseMode(mode))
        }

        override fun call(
            method: String,
            arg: String?,
            extras: Bundle?,
        ): Bundle {
            failure?.let { throw it }
            file.delete()
            return Bundle.EMPTY
        }

        override fun onCreate() = true

        override fun getType(uri: Uri): String? = null

        override fun query(
            uri: Uri,
            projection: Array<String>?,
            selection: String?,
            arguments: Array<String>?,
            order: String?,
        ): Cursor? = null

        override fun insert(
            uri: Uri,
            values: ContentValues?,
        ): Uri? = null

        override fun update(
            uri: Uri,
            values: ContentValues?,
            selection: String?,
            arguments: Array<String>?,
        ) = 0

        override fun delete(
            uri: Uri,
            selection: String?,
            arguments: Array<String>?,
        ) = 0
    }
}
