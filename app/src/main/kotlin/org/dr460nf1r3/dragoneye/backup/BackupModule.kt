package org.dr460nf1r3.dragoneye.backup

import dagger.Binds
import dagger.Lazy
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import org.dr460nf1r3.dragoneye.BuildConfig
import org.dr460nf1r3.dragoneye.core.backup.AppBackups
import org.dr460nf1r3.dragoneye.core.backup.BackedPhone
import org.dr460nf1r3.dragoneye.core.backup.BackupParts
import org.dr460nf1r3.dragoneye.core.backup.BackupStamp
import org.dr460nf1r3.dragoneye.core.backup.Backups
import org.dr460nf1r3.dragoneye.core.backup.JournalFile
import org.dr460nf1r3.dragoneye.core.backup.ProfileListStore
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.backup.SettingPart
import org.dr460nf1r3.dragoneye.core.model.AllProfileData
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.PendingEnds
import org.dr460nf1r3.dragoneye.push.AppScope
import java.time.Clock
import java.util.UUID
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal interface BackupModule {
    @Binds
    fun backups(backups: AppBackups): Backups

    companion object {
        @Provides
        fun parts(
            settings: Set<@JvmSuppressWildcards SettingPart<*>>,
            profiles: Set<@JvmSuppressWildcards ProfilePart<*>>,
        ): BackupParts = BackupParts(settings, profiles)

        @Provides
        fun phone(
            profiles: ProfileListStore,
            journal: JournalFile,
            relays: RelaysOfPhone,
            data: AllProfileData,
            pending: PendingEnds,
        ): BackedPhone =
            BackedPhone(
                profiles = profiles,
                journal = journal,
                relays = relays,
                data = data,
                pending = pending,
            )

        @Provides
        @Singleton
        fun appBackups(
            parts: BackupParts,
            phone: BackedPhone,
            clock: Clock,
            logger: Logger,
        ): AppBackups =
            AppBackups(
                parts = parts,
                phone = phone,
                stamp = BackupStamp(BuildConfig.VERSION_NAME, clock) { "${UUID.randomUUID()}" },
                logger = logger,
            )

        /** The first screen asks for it on the main thread, which must not create the [backups]. */
        @Provides
        @Singleton
        fun startRepair(
            backups: Lazy<AppBackups>,
            logger: Logger,
            @AppScope scope: CoroutineScope,
        ): StartRepair =
            StartRepair(scope) {
                if (backups.get().recover() is Outcome.Failure) logger.warn("The last restore is not complete yet")
            }
    }
}
