package org.dr460nf1r3.dragoneye.core.device.backup

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import dagger.multibindings.IntoSet
import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.assistant.connection.AssistantChoice
import org.dr460nf1r3.dragoneye.core.backup.ProfilePart
import org.dr460nf1r3.dragoneye.core.dashboard.ChoiceStore
import org.dr460nf1r3.dragoneye.core.device.DeviceFiles
import org.dr460nf1r3.dragoneye.core.device.sealed.StoredChoices
import org.dr460nf1r3.dragoneye.core.device.settings.endsOf
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then

/** The content of the stores for one profile in a backup. The logins are in core:auth. */
@Module
@InstallIn(SingletonComponent::class)
internal object ProfilePartModule {
    @Provides
    @IntoSet
    fun queries(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "queries",
            format = SavedQueries.serializer(),
            saved = { profile ->
                files.queryLogs.users(profile, files.endsOf(profile)).then { Outcome.Success(it?.let(::SavedQueries)) }
            },
            save = { profile, queries -> files.queryLogs.addUsers(profile, queries.users) },
        )

    @Provides
    @IntoSet
    fun templates(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "silence-templates",
            format = SavedTemplates.serializer(),
            saved = { profile ->
                files.templates
                    .users(profile, files.endsOf(profile))
                    .then { Outcome.Success(it?.let(::SavedTemplates)) }
            },
            save = { profile, templates -> files.templates.addUsers(profile, templates.users) },
            accepts = { it.isValid },
        )

    @Provides
    @IntoSet
    fun choices(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "choices",
            format = StoredChoices.OfUser.serializer(),
            saved = { profile -> files.choices.user(profile, files.endsOf(profile)) },
            save = files.choices::addUser,
            accepts = { it.dashboards.size <= ChoiceStore.LIMIT },
        )

    @Provides
    @IntoSet
    fun notifications(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "notifications",
            format = NotificationChoices.serializer(),
            saved = { profile ->
                files.notifications.saved
                    .read(profile)
                    .then { Outcome.Success(it?.choices()) }
            },
            save = { profile, choices -> files.notifications.saved.add(profile, choices.toState()) },
            accepts = { it.isValid },
        )

    @Provides
    @IntoSet
    fun offline(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "offline",
            format = OfflineChoices.serializer(),
            saved = { profile ->
                files.offline.saved
                    .read(profile)
                    .then { Outcome.Success(it?.choices()) }
            },
            save = { profile, choices -> files.offline.saved.add(profile, choices.toState()) },
        )

    /** A choice with a connection that the phone does not have is an assistant that is off. */
    @Provides
    @IntoSet
    fun assistant(files: DeviceFiles): ProfilePart<*> =
        SavedOfProfile(
            name = "assistant",
            format = AssistantChoice.serializer(),
            saved = files.assistant::savedChoice,
            save = files.assistant::addChoice,
        )

    private suspend fun DeviceFiles.endsOf(profile: ProfileId): List<ProfileEnd> =
        pendingEnds.ends.first().endsOf(profile)
}
