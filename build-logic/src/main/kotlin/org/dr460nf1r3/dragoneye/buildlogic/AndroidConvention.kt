package org.dr460nf1r3.dragoneye.buildlogic

import com.android.build.api.dsl.CommonExtension
import com.android.build.api.dsl.Lint
import org.gradle.api.JavaVersion

internal const val TARGET_SDK = 37
private const val COMPILE_SDK = 37
private const val COMPILE_SDK_MINOR = 2
private const val MIN_SDK = 36

internal fun CommonExtension.configureAndroid() {
    compileSdk {
        version =
            release(COMPILE_SDK) {
                minorApiLevel = COMPILE_SDK_MINOR
            }
    }
    buildToolsVersion = "37.0.0"
    defaultConfig.minSdk = MIN_SDK
    compileOptions.apply {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
    testOptions.unitTests.isIncludeAndroidResources = true
    lint.configureLint()
}

private fun Lint.configureLint() {
    warningsAsErrors = true
    checkAllWarnings = true
}
