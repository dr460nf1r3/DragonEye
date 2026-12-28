package org.dr460nf1r3.dragoneye.core.chart.panel

import android.content.res.Resources
import android.view.KeyEvent
import android.view.KeyboardShortcutGroup
import android.view.KeyboardShortcutInfo
import android.view.Menu
import android.view.Window
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.input.key.nativeKeyCode
import androidx.compose.ui.platform.LocalResources
import org.dr460nf1r3.dragoneye.core.chart.R
import org.dr460nf1r3.dragoneye.core.ui.state.StableList

/** Lists the keys of the chart in the shortcut helper of Android while the chart is on the screen. */
@Composable
internal fun ChartShortcuts(
    commands: StableList<ChartCommand>,
    axis: ViewAxis,
) {
    val window = LocalActivity.current?.window
    val resources = LocalResources.current
    DisposableEffect(keys = arrayOf(window, resources, commands, axis.isTime)) {
        val original = window?.callback
        val callback = original?.let { ShortcutCallback(it, chartShortcuts(resources, commands, axis)) }
        if (callback != null) window.callback = callback
        onDispose {
            callback?.shortcuts = null
            if (callback != null && window.callback === callback) window.callback = original
        }
    }
}

private fun chartShortcuts(
    resources: Resources,
    commands: List<ChartCommand>,
    axis: ViewAxis,
): KeyboardShortcutGroup =
    KeyboardShortcutGroup(
        resources.getString(R.string.chart_shortcuts),
        commands.map { command ->
            KeyboardShortcutInfo(
                resources.getString(command.labelOn(axis)),
                command.keys.first().nativeKeyCode,
                if (command.hasShift == true) KeyEvent.META_SHIFT_ON else 0,
            )
        },
    )

/**
 * Android asks only the callback of the window for the shortcuts, and not a view. Kotlin does not delegate the default
 * methods of a Java interface, so both of them are here.
 */
private class ShortcutCallback(
    private val original: Window.Callback,
    var shortcuts: KeyboardShortcutGroup?,
) : Window.Callback by original {
    override fun onProvideKeyboardShortcuts(
        data: MutableList<KeyboardShortcutGroup>,
        menu: Menu?,
        deviceId: Int,
    ) {
        original.onProvideKeyboardShortcuts(data, menu, deviceId)
        shortcuts?.let(data::add)
    }

    override fun onPointerCaptureChanged(hasCapture: Boolean) {
        original.onPointerCaptureChanged(hasCapture)
    }
}
