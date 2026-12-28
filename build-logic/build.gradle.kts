plugins {
    `kotlin-dsl`
}

dependencies {
    implementation(libs.gradle.android)
    implementation(libs.gradle.baseline.profile)
    implementation(libs.gradle.compose.compiler)
    implementation(libs.gradle.dependency.analysis)
    implementation(libs.gradle.detekt)
    implementation(libs.gradle.hilt)
    implementation(libs.gradle.kotlin)
    implementation(libs.gradle.kotlin.serialization)
    implementation(libs.gradle.kover)
    implementation(libs.gradle.ksp)
    implementation(libs.gradle.roborazzi)

    testImplementation(libs.junit)
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}
