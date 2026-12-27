import org.dr460nf1r3.dragoneye.buildlogic.TARGET_SDK
import org.dr460nf1r3.dragoneye.buildlogic.configureAndroid

// A module whose code runs on a device and operates the app.
plugins {
    id("com.android.test")
    id("dragoneye.quality")
}

android {
    configureAndroid()
    defaultConfig.targetSdk = TARGET_SDK
    defaultConfig.testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}
