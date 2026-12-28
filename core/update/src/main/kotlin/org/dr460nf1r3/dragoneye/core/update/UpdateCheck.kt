package org.dr460nf1r3.dragoneye.core.update

import kotlinx.coroutines.flow.first
import org.dr460nf1r3.dragoneye.core.model.Outcome
import java.time.Clock

/** Asks for the latest release and tells the user about a new one. */
public class UpdateCheck(
    private val source: ReleaseSource,
    private val settings: UpdateSettings,
    private val display: UpdateDisplay,
    private val installed: ReleaseVersion,
    private val clock: Clock,
) {
    /** Gives the reason if the check failed. Without the consent of the user it does nothing. */
    public suspend fun run(): CheckFailure? {
        if (!settings.state.first().isOn) return null
        return when (val answer = source.latest()) {
            is ReleaseAnswer.Failed -> answer.failure
            is ReleaseAnswer.Found -> null.also { keep(answer.release) }
        }
    }

    // The user can turn the check off while GitHub answers.
    private suspend fun keep(release: Release) {
        var isNews = false
        val saved =
            settings.update { state ->
                isNews = state.isOn && release.version > installed && release.version != state.announced
                when {
                    !state.isOn -> state
                    isNews -> state.withResult(release).copy(announced = release.version)
                    else -> state.withResult(release)
                }
            }
        if (isNews && saved is Outcome.Success) display.announce(release.version)
    }

    private fun UpdateState.withResult(release: Release) = copy(latest = release, checkedAt = clock.instant())
}
