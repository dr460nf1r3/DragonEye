package org.dr460nf1r3.dragoneye.core.device.settings

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.alerts.LabelMatcher
import org.dr460nf1r3.dragoneye.core.alerts.template.SilenceTemplate
import org.dr460nf1r3.dragoneye.core.alerts.template.with
import org.dr460nf1r3.dragoneye.core.device.sealed.SealedFilesRule
import org.dr460nf1r3.dragoneye.core.model.Profile
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
internal class TemplateProfileDataTest : SettingsProfileDataTest(ENDS_OF_AN_ADDRESS) {
    @get:Rule
    internal val phone = SealedFilesRule()
    override val data by lazy { FileSilenceTemplateStore(phone.storage(), logger, digests) }

    override suspend fun write(profile: Profile) {
        val matcher = LabelMatcher(name = "instance", value = "web-1")
        val template = SilenceTemplate(name = "Reboot", matchers = listOf(matcher), minutes = 30, comment = "")
        data.update(profile.id) { it.with(template) }
    }

    override suspend fun hasData(profile: Profile): Boolean = data.templates(profile.id).first().isNotEmpty()
}
