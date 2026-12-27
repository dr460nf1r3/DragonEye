package org.dr460nf1r3.dragoneye

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import dagger.hilt.android.AndroidEntryPoint
import org.dr460nf1r3.dragoneye.core.ui.theme.DragonEyeTheme
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var motionPreference: MotionPreference

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            DragonEyeTheme(isMotionRemoved = motionPreference.isMotionRemoved()) { StartScreen() }
        }
    }
}
