import org.dr460nf1r3.dragoneye.buildlogic.TARGET_SDK
import org.dr460nf1r3.dragoneye.buildlogic.configureAndroid

plugins {
    id("com.android.library")
    id("dragoneye.quality")
}

android {
    configureAndroid()
    lint.targetSdk = TARGET_SDK
    testOptions.targetSdk = TARGET_SDK
}
