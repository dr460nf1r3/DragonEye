package org.dr460nf1r3.dragoneye.surface.setup

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import org.dr460nf1r3.dragoneye.core.ui.theme.rememberIsMotionRemoved
import org.dr460nf1r3.dragoneye.surface.surfaces
import org.dr460nf1r3.dragoneye.surface.widget.ChartWidgetReceiver
import org.dr460nf1r3.dragoneye.surface.widget.StatWidgetReceiver

/** Android opens it for a new widget and removes the widget if the user leaves without an answer. */
internal class WidgetSetupActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        val request = request()
        if (request == null) {
            finish()
            return
        }
        setResult(RESULT_CANCELED, resultOf(request))
        val settings = setup.appearance()
        setContent {
            val appearance by settings.appearance.collectAsStateWithLifecycle(initialValue = null)
            appearance?.let { chosen ->
                DragonEyeTheme(isMotionRemoved = rememberIsMotionRemoved(), colors = chosen.colors) {
                    setup.gate().Guard {
                        val viewModel = viewModel { setup.viewModel() }
                        SideEffect(viewModel) { viewModel.start(request) }
                        WidgetSetupRoute(
                            viewModel = viewModel,
                            onDone = { close(request) },
                            onCancel = ::finish,
                            onOpenApp = { startActivity(surfaces.surfaceLinks().open(null)) },
                        )
                    }
                }
            }
        }
    }

    private fun close(request: SetupRequest) {
        setResult(RESULT_OK, resultOf(request))
        finish()
    }

    // Null if the widget does not exist, for example because the user deleted it in the meantime.
    private fun request(): SetupRequest? {
        val widget = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val provider = AppWidgetManager.getInstance(this).getAppWidgetInfo(widget)?.provider ?: return null
        val kind =
            when (provider.className) {
                StatWidgetReceiver::class.java.name -> SetupRequest.Kind.STAT
                ChartWidgetReceiver::class.java.name -> SetupRequest.Kind.CHART
                else -> SetupRequest.Kind.ALERTS
            }
        return SetupRequest(widget, kind)
    }

    companion object {
        fun intentOf(
            context: Context,
            widget: Int,
        ): Intent =
            Intent(context, WidgetSetupActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widget)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        fun resultOf(request: SetupRequest) = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, request.widget)
    }
}
