package org.dr460nf1r3.dragoneye.shell

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import org.dr460nf1r3.dragoneye.link.LinkedScreens

internal const val EDITOR = "editor"

/** The shell with screens of the test, in a process that can end. A screen has the tag [EDITOR] at its field. */
internal class ShellRun(
    private val compose: ComposeContentTestRule,
) {
    private val links = Channel<LinkedScreens>(Channel.UNLIMITED)
    private var process by mutableStateOf(SaveableStateRegistry(restoredValues = null) { true })
    private var isRunning by mutableStateOf(true)
    private lateinit var dispatcher: OnBackPressedDispatcher

    /** One for each screen that was open, also after its end. */
    val models = mutableListOf<ScreenModel>()
    val editor get() = compose.onNodeWithTag(EDITOR)
    val hasWayBack: Boolean get() = compose.runOnIdle { dispatcher.hasEnabledCallbacks() }

    fun show(shell: @Composable (links: Flow<LinkedScreens>, newModel: () -> ScreenModel) -> Unit) {
        val shownLinks = links.receiveAsFlow()
        val newModel = { ScreenModel().also(models::add) }
        compose.setContent {
            dispatcher = checkNotNull(LocalOnBackPressedDispatcherOwner.current).onBackPressedDispatcher
            CompositionLocalProvider(LocalSaveableStateRegistry provides process) {
                if (isRunning) shell(shownLinks, newModel)
            }
        }
    }

    fun open(link: LinkedScreens) {
        links.trySend(link)
        compose.waitForIdle()
    }

    fun onBack(gesture: OnBackPressedDispatcher.() -> Unit) {
        compose.runOnIdle { dispatcher.gesture() }
        compose.waitForIdle()
    }

    fun save(): Map<String, List<Any?>> = compose.runOnIdle { process.performSave() }

    /** The [change] happens before the next process shows something. */
    fun restart(change: () -> Unit) {
        val saved = save()
        isRunning = false
        compose.waitForIdle()
        change()
        process = SaveableStateRegistry(saved) { true }
        isRunning = true
        compose.waitForIdle()
    }
}
