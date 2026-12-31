package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.Flow
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplateStore
import org.dr460nf1r3.dragoneye.core.auth.JsonDataSerializer
import org.dr460nf1r3.dragoneye.core.auth.SealedStorage
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileData
import org.dr460nf1r3.dragoneye.core.model.ProfileEnd
import org.dr460nf1r3.dragoneye.core.model.ProfileId
import org.dr460nf1r3.dragoneye.core.model.then

/** The templates have the same ends as the saved queries, because both are the work of their user. */
internal class FileSilenceTemplateStore(
    storage: SealedStorage,
    logger: Logger,
    owners: StoredProfileOwners,
) : SilenceTemplateStore,
    ProfileData {
    private val file =
        OwnedFile(
            file = storage.open(CONTENT, JsonDataSerializer(StoredTemplates.serializer(), StoredTemplates())),
            content = CONTENT,
            empty = StoredTemplates(),
            logger = logger,
            owners = owners,
        )

    override fun templates(profile: ProfileId): Flow<List<SilenceTemplate>> =
        file.valueOf(profile, nothing = emptyList()) { stored, user -> stored.templatesOf(profile, user) }

    override suspend fun update(
        profile: ProfileId,
        change: (List<SilenceTemplate>) -> List<SilenceTemplate>,
    ): Outcome<Unit> =
        file.update(profile) { stored, user -> stored.with(profile, user, change(stored.templatesOf(profile, user))) }

    override suspend fun forget(
        profile: ProfileId,
        end: ProfileEnd,
    ): Outcome<Unit> =
        if (deletesTemplates(end)) file.save { StoredTemplates(it.users - profile) } else Outcome.Success(Unit)

    /** All users of the [profile] by their digest, or null if a pending one of the [ends] deletes their templates. */
    suspend fun users(
        profile: ProfileId,
        ends: List<ProfileEnd>,
    ): Outcome<Map<String, List<SilenceTemplate>>?> =
        file.read().then { stored -> Outcome.Success(stored.users[profile]?.takeIf { ends.none(::deletesTemplates) }) }

    suspend fun addUsers(
        profile: ProfileId,
        users: Map<String, List<SilenceTemplate>>,
    ): Outcome<Unit> = file.save { StoredTemplates(it.users + (profile to users)) }

    private fun deletesTemplates(end: ProfileEnd): Boolean =
        when (end) {
            ProfileEnd.SIGNED_OUT, ProfileEnd.SESSION_ENDED -> false
            ProfileEnd.DELETED, ProfileEnd.MOVED -> true
        }

    private companion object {
        const val CONTENT = "silence-templates"
    }
}
