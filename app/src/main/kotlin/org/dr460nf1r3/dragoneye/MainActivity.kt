package org.dr460nf1r3.dragoneye

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import org.dr460nf1r3.dragoneye.core.device.unlock.PromptedUnlock
import org.dr460nf1r3.dragoneye.core.model.Logger
import org.dr460nf1r3.dragoneye.core.ui.state.LocalPanelLogger
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.rememberIsMotionRemoved
import org.dr460nf1r3.dragoneye.feature.settings.login.LoginViewModel
import org.dr460nf1r3.dragoneye.link.LinkViewModel
import org.dr460nf1r3.dragoneye.link.link
import org.dr460nf1r3.dragoneye.link.sharedText
import org.dr460nf1r3.dragoneye.lock.AppLockViewModel
import org.dr460nf1r3.dragoneye.login.BrowserEnd
import org.dr460nf1r3.dragoneye.login.LoginBrowser
import org.dr460nf1r3.dragoneye.login.loginRedirect
import org.dr460nf1r3.dragoneye.shell.ShellViewModel
import javax.inject.Inject

private val TAGS_FOR_UI_AUTOMATOR = Modifier.semantics { testTagsAsResourceId = true }

/** Gets the end of a login also while the app is locked, because the lock only covers the screens. */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject internal lateinit var unlock: PromptedUnlock

    @Inject internal lateinit var logger: Logger

    private val login: LoginViewModel by viewModels()
    private val shell: ShellViewModel by viewModels()
    private val appLock: AppLockViewModel by viewModels()
    private val links: LinkViewModel by viewModels()
    private val browser = LoginBrowser(this, ::finishBrowserStep)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) follow(intent)
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) { login.requests.collect(browser::open) }
        }
        lifecycleScope.launch {
            appLock.enabled.collect { isEnabled -> setRecentsScreenshotEnabled(isEnabled == false) }
        }
        setContent {
            val isMotionRemoved = rememberIsMotionRemoved()
            val colors by shell.colors.collectAsStateWithLifecycle()
            colors?.let { chosen ->
                DragonEyeTheme(isMotionRemoved = isMotionRemoved, colors = chosen) {
                    CompositionLocalProvider(LocalPanelLogger provides logger) {
                        DragonEyeApp(
                            isMotionRemoved = isMotionRemoved,
                            login = login,
                            appLock = appLock,
                            links = links,
                            shell = shell,
                            unlock = unlock,
                            modifier = TAGS_FOR_UI_AUTOMATOR,
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        follow(intent)
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) appLock.lock()
    }

    private fun follow(intent: Intent) {
        intent.loginRedirect()?.let(login::complete)
        intent.link()?.let(links::open)
        intent.sharedText()?.let(links::share)
    }

    private fun finishBrowserStep(end: BrowserEnd) {
        when (end) {
            is BrowserEnd.Redirect -> login.complete(end.address)
            BrowserEnd.Closed -> login.cancel()
            BrowserEnd.Missing -> login.reportMissingBrowser()
        }
    }
}
