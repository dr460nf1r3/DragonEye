package org.dr460nf1r3.dragoneye.feature.settings.backup

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.dr460nf1r3.dragoneye.core.backup.Backups
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object BackupModule {
    @Provides
    fun files(
        @ApplicationContext context: Context,
    ): BackupFiles = ResolverBackupFiles(context.contentResolver)

    @Provides
    @Singleton
    fun run(backups: Backups): RestoreRun = RestoreRun(backups, scopeOfRestores())
}

internal fun scopeOfRestores(dispatcher: CoroutineDispatcher = Dispatchers.Default): CoroutineScope =
    CoroutineScope(SupervisorJob() + dispatcher)
