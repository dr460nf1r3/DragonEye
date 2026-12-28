import org.dr460nf1r3.dragoneye.buildlogic.TARGET_SDK
import org.dr460nf1r3.dragoneye.buildlogic.configureAndroid
import org.dr460nf1r3.dragoneye.buildlogic.versionCodeOf

// What the app of the phone and the app of the watch share.
plugins {
    id("com.android.application")
    id("dragoneye.quality")
    id("dragoneye.hilt")
}

android {
    configureAndroid()
    defaultConfig.targetSdk = TARGET_SDK
    // R8 and resource shrinking. There is no signing configuration, because scripts/sign-release.sh signs the APKs and
    // no code of a Gradle plugin thus runs next to the signing key.
    buildTypes.named("release") { optimization.enable = true }
    // AGP encrypts this list of the dependencies for Google Play, so nobody else can read what is in the APK.
    dependenciesInfo {
        includeInApk = false
        includeInBundle = false
    }
    androidResources {
        generateLocaleConfig = true
        // The libraries of Google have more languages, and a screen would mix them.
        localeFilters += listOf("en", "de")
    }
}

androidComponents {
    finalizeDsl { android ->
        android.defaultConfig.versionCode = versionCodeOf(android.defaultConfig.versionName.orEmpty())
    }
}
