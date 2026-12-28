package org.dr460nf1r3.dragoneye.feature.settings.update

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.model.Outcome
import org.dr460nf1r3.dragoneye.core.model.ProfileStore
import org.dr460nf1r3.dragoneye.core.surface.SurfaceStore
import org.dr460nf1r3.dragoneye.core.ui.feed.KEEP_FOR_ROTATION
import org.dr460nf1r3.dragoneye.core.update.InstalledApp
import org.dr460nf1r3.dragoneye.core.update.Release
import org.dr460nf1r3.dragoneye.core.update.ReleaseSource
import org.dr460nf1r3.dragoneye.core.update.UpdateCheck
import org.dr460nf1r3.dragoneye.core.update.UpdateSettings
import org.dr460nf1r3.dragoneye.core.update.UpdateState
import org.dr460nf1r3.dragoneye.core.update.cardFor
import org.dr460nf1r3.dragoneye.core.update.changelogLines
import org.dr460nf1r3.dragoneye.core.update.choose
import org.dr460nf1r3.dragoneye.core.update.isNextAfter
import org.dr460nf1r3.dragoneye.core.update.noticeFor
import org.dr460nf1r3.dragoneye.core.update.seen
import javax.inject.Inject

/** For each place that tells the user about versions: the onboarding, the start screen and the settings. */
@HiltViewModel
class UpdateViewModel
    @Inject
    constructor(
        private val settings: UpdateSettings,
        private val updateCheck: UpdateCheck,
        private val source: ReleaseSource,
        private val installed: InstalledApp,
        profiles: ProfileStore,
        surfaces: SurfaceStore,
    ) : ViewModel() {
        private val progress = MutableStateFlow(UpdateProgress())

        /** Null until the phone has read the settings. */
        val state: StateFlow<UpdatesState?> =
            combine(
                flow = settings.state,
                flow2 = profiles.profiles,
                flow3 = surfaces.state,
                flow4 = progress,
            ) { saved, all, surfaces, progress ->
                UpdatesState(
                    installed = installed.version.toString(),
                    isOn = saved.isOn,
                    checkedAt = saved.checkedAt,
                    notice = saved.noticeFor(installed.version)?.let { noticeOf(it, surfaces.hasWatch) },
                    card = saved.cardFor(installed.version, hasProfile = all.isNotEmpty()),
                    ownWatchFile = installed.watchFileOf(installed.version).takeIf { surfaces.hasWatch },
                    progress = progress,
                )
            }.stateIn(viewModelScope, KEEP_FOR_ROTATION, null)

        val ownChanges: Changes by lazy {
            Changes(
                version = installed.version.toString(),
                lines = changelogLines(installed.changes),
                page = null,
                hasVersionsBetween = false,
            )
        }

        fun choose(isOn: Boolean) {
            save { it.choose(isOn) }
        }

        /** Call it when the user has closed the news of the installed version. */
        fun keepSeen() {
            save { it.seen(installed.version) }
        }

        fun check() {
            if (progress.value.isChecking) return
            progress.value = UpdateProgress(isChecking = true)
            viewModelScope.launch { progress.value = UpdateProgress(failure = updateCheck.run()) }
        }

        private fun save(change: (UpdateState) -> UpdateState) {
            viewModelScope.launch {
                progress.value = UpdateProgress(isSaveFailed = settings.update(change) is Outcome.Failure)
            }
        }

        private fun noticeOf(
            release: Release,
            hasWatch: Boolean,
        ): UpdateNotice =
            UpdateNotice(
                version = release.version.toString(),
                file = installed.fileOf(release.version),
                watchFile = installed.watchFileOf(release.version).takeIf { hasWatch },
                changes =
                    Changes(
                        version = release.version.toString(),
                        lines = changelogLines(release.changes),
                        page = source.pageOf(release.version),
                        hasVersionsBetween = !release.version.isNextAfter(installed.version),
                    ),
            )
    }
