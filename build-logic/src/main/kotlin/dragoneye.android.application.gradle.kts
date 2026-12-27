import org.dr460nf1r3.dragoneye.buildlogic.TARGET_SDK
import org.dr460nf1r3.dragoneye.buildlogic.configureAndroid
import org.dr460nf1r3.dragoneye.buildlogic.versionCodeOf

plugins {
    id("com.android.application")
    id("dragoneye.quality")
    id("dragoneye.android.compose")
    id("dragoneye.hilt")
}

android {
    configureAndroid()
    defaultConfig.targetSdk = TARGET_SDK
}

androidComponents {
    finalizeDsl { android ->
        android.defaultConfig.versionCode = versionCodeOf(android.defaultConfig.versionName.orEmpty())
    }
}
