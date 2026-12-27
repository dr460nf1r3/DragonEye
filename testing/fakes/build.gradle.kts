plugins {
    id("dragoneye.jvm.library")
}

dependencies {
    api(project(":core:auth"))
    api(project(":core:dashboard"))
    api(project(":core:model"))
    api(libs.androidx.datastore.core)
    api(libs.kotlinx.coroutines.core)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
